package `in`.tuwi.yogaphone.focus

import `in`.tuwi.yogaphone.pro.*
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import `in`.tuwi.yogaphone.YogaApplication
import `in`.tuwi.yogaphone.data.AppModel
import `in`.tuwi.yogaphone.data.db.FocusScheduleEntity
import `in`.tuwi.yogaphone.data.db.FocusSessionEntity
import `in`.tuwi.yogaphone.data.db.TimeboxSessionEntity
import `in`.tuwi.yogaphone.data.db.PlannedBreakEntity
import `in`.tuwi.yogaphone.usage.AppClassification
import `in`.tuwi.yogaphone.usage.AppClassifier
import `in`.tuwi.yogaphone.resist.ResistanceLadder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FocusUiState(
    val timebox: TimeboxSessionEntity? = null,
    val focus: FocusSessionEntity? = null,
    val preferences: FocusPreferences = FocusPreferences(),
    val schedules: List<FocusScheduleEntity> = emptyList(),
    val classifications: Map<String, AppClassification> = emptyMap(),
    val now: Long = System.currentTimeMillis(),
    val streak: Int = 0,
    val resistedToday: Int = 0,
    val plannedBreaks: List<PlannedBreakEntity> = emptyList(),
    val activeBreak: PlannedBreakEntity? = null,
) {
    val focusActive: Boolean get() = focus != null

    fun isDistracting(pkg: String) = classifications[pkg]?.distracting == true

    /** Distracting apps not explicitly allowed are paused while focus is on. Essential apps never are. */
    fun pausedByFocus(pkg: String) = focusActive && isDistracting(pkg) && pkg !in preferences.focusAllowed

    val timeboxRemainingMs: Long? get() = timebox?.takeIf { it.isLive }?.clock?.remainingMs(now)
}

/** What the launcher should do when the user taps an app. */
sealed interface LaunchDecision {
    data object Open : LaunchDecision
    data class Pause(
        val seconds: Int,
        val duringFocus: Boolean,
        val choices: List<Int>,
        val preselected: Int,
        val opensToday: Int,
        val resistedToday: Int,
    ) : LaunchDecision
}

class FocusViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as YogaApplication
    private val repository = app.focusRepository
    private val breakRepository = app.breakRepository
    private val classifier = AppClassifier(application)
    private val ticker = MutableStateFlow(System.currentTimeMillis())
    private val streak = MutableStateFlow(0)
    private val resistedToday = MutableStateFlow(0)

    private val classifications = combine(app.appRepository.apps, app.database.appEntryDao().observeAll()) { apps, entries ->
        val byPackage = entries.associateBy { it.packageName }
        apps.map { it.appPackage }.distinct().associateWith { classifier.classify(it, byPackage[it]) }
    }.flowOn(Dispatchers.IO)

    private val sessions = combine(repository.latestTimebox, repository.activeFocus, repository.schedules) { t, f, s -> Triple(t, f, s) }

    private val dailyCounts = combine(streak, resistedToday) { currentStreak, resisted -> currentStreak to resisted }
    private val countsAndBreaks = combine(dailyCounts, breakRepository.breaks) { counts, breaks -> counts to breaks }
    private val rawState = combine(sessions, repository.prefs.preferences, classifications, ticker, countsAndBreaks) { s, p, c, now, data ->
        val breaks = data.second
        FocusUiState(s.first, s.second, p, s.third, c, now, data.first.first, data.first.second,
            breaks, breaks.lastOrNull { it.isActive(now) })
    }
    val state: StateFlow<FocusUiState> = combine(rawState, app.proRepository.state) { raw, pro ->
        if (ProGate.allows(ProFeature.FOCUS, pro)) raw else raw.copy(focus = null, timebox = null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusUiState())

    init {
        viewModelScope.launch {
            while (true) { ticker.value = System.currentTimeMillis(); delay(15_000) }
        }
    }

    /** Called when the launcher comes to the foreground. */
    fun refresh() = viewModelScope.launch {
        ticker.value = System.currentTimeMillis()
        runCatching { repository.reconcile() }
        runCatching {
            app.organizeRepository.reconcileSchedules()?.profile?.let { if (it.focusOnActivate) repository.startFocus(null) }
        }
        runCatching { app.quietRepository.reconcileGreyscale() }
        streak.value = runCatching { repository.streak() }.getOrDefault(0)
        resistedToday.value = runCatching { repository.interventionCountsToday("").second }.getOrDefault(0)
    }

    /** [overLimit] comes from the usage state the caller already holds; a fresh usage scan would delay every tap. */
    suspend fun decide(app: AppModel, overLimit: Boolean = false): LaunchDecision {
        val current = state.value
        val pkg = app.appPackage
        val prefs = repository.prefs.preferences.first()
        val pro = this.app.proRepository.current()
        val focusPause = ProGate.allows(ProFeature.FOCUS, pro) && current.pausedByFocus(pkg)
        if (!current.focusActive && current.activeBreak?.frees(pkg, current.isDistracting(pkg)) == true) {
            return LaunchDecision.Open
        }
        val eligible = current.classifications.filter { it.value.distracting && it.key !in prefs.delayOptOut }.keys
        val pauseAllowed = ProGate.allows(ProFeature.EXTRA_MINDFUL_APPS, pro) || pkg in freeQuota(eligible, 3)
        val delayPause = pauseAllowed && prefs.delayEnabled && current.isDistracting(pkg) && pkg !in prefs.delayOptOut
        if (!focusPause && !delayPause) return LaunchDecision.Open
        val now = System.currentTimeMillis()
        if (repository.prefs.hasActivePausePass(pkg, now)) {
            return LaunchDecision.Open
        }
        val (opensToday, resisted) = repository.interventionCountsToday(pkg)
        resistedToday.value = resisted
        val choices = ResistanceLadder.choices(opensToday, overLimit)
        val selected = PausePassGate.preselect(repository.prefs.lastPassMinutes(pkg), prefs.dontAskMinutes, choices)
        val seconds = ResistanceLadder.waitSeconds(
            prefs.delaySeconds, opensToday, ResistanceLadder.PAUSE_CAP_SECONDS, overLimit,
        ) + if (focusPause) 5 else 0
        return LaunchDecision.Pause(seconds, focusPause, choices, selected, opensToday, resisted)
    }

    fun pauseOutcome(app: AppModel, continued: Boolean, duringFocus: Boolean, purpose: String?, minutes: Int? = null) = viewModelScope.launch {
        repository.recordIntervention(if (duringFocus) "FOCUS_OVERRIDE" else "DELAY", app.appPackage,
            if (continued) "CONTINUED" else "WENT_BACK", purpose)
        if (continued) {
            minutes?.let { repository.recordPausePass(app.appPackage, app.displayLabel, it, purpose) }
            if (duringFocus) repository.recordFocusOverride()
        } else {
            resistedToday.value += 1
        }
    }

    fun startTimebox(minutes: Int, purpose: String?, boundPackage: String?) = launch { repository.startTimebox(minutes, purpose, boundPackage) }
    fun pauseTimebox() = launch { repository.pauseTimebox() }
    fun resumeTimebox() = launch { repository.resumeTimebox() }
    fun stopTimebox() = launch { repository.stopTimebox() }
    fun extendTimebox(minutes: Int) = launch { repository.extendTimebox(minutes) }
    fun acknowledgeTimebox() = launch { repository.acknowledgeTimebox() }

    fun startFocus(minutes: Int?) = launch { repository.startFocus(minutes); app.quietRepository.reconcileGreyscale() }
    fun endFocus() = launch { repository.endFocus(); app.quietRepository.reconcileGreyscale() }

    fun saveSchedule(schedule: FocusScheduleEntity) = launch { repository.saveSchedule(schedule) }
    fun deleteSchedule(id: Long) = launch { repository.deleteSchedule(id) }

    fun saveBreak(draft: BreakDraft, onResult: (SaveBreakResult) -> Unit = {}) = viewModelScope.launch {
        val result = runCatching { breakRepository.save(draft) }
            .getOrElse { SaveBreakResult.Rejected(BreakValidation(setOf(BreakViolation.DURATION))) }
        ticker.value = System.currentTimeMillis()
        onResult(result)
    }
    fun endBreak(id: Long) = launch { breakRepository.endEarly(id) }
    fun breakDefaults() = Triple(breakRepository.lastDay(), breakRepository.lastStartMinute(), breakRepository.lastEndMinute())

    fun setDelayEnabled(value: Boolean) = launch { repository.prefs.setDelayEnabled(value) }
    fun setPauseOutsideLaunches(value: Boolean) = launch { repository.prefs.setPauseOutsideLaunches(value) }
    fun setShowPassTimer(value: Boolean) = launch { repository.prefs.setShowPassTimer(value) }
    fun setDelaySeconds(value: Int) = launch { repository.prefs.setDelaySeconds(value) }
    fun setDontAskMinutes(value: Int) = launch { repository.prefs.setDontAskMinutes(value) }
    fun setDelayOptOut(pkg: String, value: Boolean) = launch { repository.prefs.setDelayOptOut(pkg, value) }
    fun setFocusAllowed(pkg: String, value: Boolean) = launch { repository.prefs.setFocusAllowed(pkg, value) }
    fun setFocusGreyscale(value: Boolean) = launch { repository.prefs.setFocusGreyscale(value); app.quietRepository.reconcileGreyscale() }
    fun setFocusDnd(value: Boolean) = launch { repository.prefs.setFocusDnd(value) }

    fun system() = repository.system()

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }
            // Tick after the change so "time left" is measured from the new state, not a stale clock.
            ticker.value = System.currentTimeMillis()
        }
    }
}
