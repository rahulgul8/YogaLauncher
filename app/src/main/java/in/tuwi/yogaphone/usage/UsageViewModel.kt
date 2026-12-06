package `in`.tuwi.yogaphone.usage

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import `in`.tuwi.yogaphone.YogaApplication
import `in`.tuwi.yogaphone.data.AppModel
import `in`.tuwi.yogaphone.data.db.UsageRuleEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class UsageUiState(val snapshot: UsageSnapshot = UsageSnapshot(), val preferences: UsagePreferences = UsagePreferences(),
    val rules: List<UsageRuleEntity> = emptyList(), val apps: List<AppModel> = emptyList(), val loading: Boolean = true,
    val urgentAccess: UrgentAccessState = UrgentAccessState())
class UsageViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as YogaApplication
    private val repository = app.usageRepository
    private val snapshot = MutableStateFlow(UsageSnapshot())
    private val loading = MutableStateFlow(true)
    private val baseState = combine(snapshot, app.usagePrefs.preferences, repository.rules, app.appRepository.apps, loading) { s, p, r, a, l ->
        UsageUiState(s, p, r, a, l)
    }
    val state = combine(baseState, app.urgentAccessRepository.state) { base, urgent -> base.copy(urgentAccess = urgent) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UsageUiState())
    private var refreshJob: Job? = null
    private var refreshAgain = false
    fun refresh() {
        if (refreshJob?.isActive == true) { refreshAgain = true; return }
        refreshJob = viewModelScope.launch {
            do {
                refreshAgain = false
            try { snapshot.value = repository.check(archiveYesterday = true) }
            catch (_: Exception) { snapshot.value = UsageSnapshot(access = UsageAccess.granted(app), error = "Usage could not be read. Please try again.") }
            finally { loading.value = false }
            } while (refreshAgain)
        }
    }
    fun preferences(transform: (UsagePreferences) -> UsagePreferences) = viewModelScope.launch {
        app.usagePrefs.update(transform); refresh()
    }
    fun saveRule(pkg: String?, minutes: Int?) = viewModelScope.launch { repository.saveRule(pkg, minutes); refresh() }
    fun saveCategoryRule(categoryId: String, minutes: Int?) = viewModelScope.launch { repository.saveCategoryRule(categoryId, minutes); refresh() }
    fun threshold(value: Int) = viewModelScope.launch { repository.setThreshold(value); refresh() }
    fun classify(pkg: String, essential: Boolean, distracting: Boolean) = viewModelScope.launch {
        repository.classify(pkg, essential, distracting); refresh()
    }
    fun snooze() = viewModelScope.launch { repository.snoozeToday() }

    /** Hours, unlocks and finished goals for each day of the week ending [today], for the Usage view. */
    suspend fun weekDetails(today: java.time.LocalDate): Map<java.time.LocalDate, UsageDayDetails> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val zone = java.time.ZoneId.systemDefault()
                val days = UsageDetails.weekDays(today)
                val first = days.first()
                val usage = app.database.usageDao()
                val focus = app.database.focusDao()
                val hours = usage.hours(first.toString(), today.toString()).groupBy { it.date }
                val unlocks = usage.days(first.toString(), today.toString()).associate { it.date to it.unlocks }
                val since = first.atStartOfDay(zone).toInstant().toEpochMilli()
                val timeboxes = focus.timeboxesSince(since)
                val sessions = focus.focusSince(since)
                days.associateWith { day ->
                    val goals = `in`.tuwi.yogaphone.insights.DayAchievementsBuilder
                        .build(day, zone, emptyList(), null, timeboxes, sessions, 0).goals
                    UsageDayDetails(day, UsageDetails.hourValues(hours[day.toString()].orEmpty()), unlocks[day.toString()], goals)
                }
            }.getOrDefault(emptyMap())
        }
    /** Opens, the longest stretch and pickups for one day, read live from Android (null without access or data). */
    suspend fun moments(day: java.time.LocalDate): UsageMoments? =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            AndroidUsageReader(app).readMoments(day, excludedPackages = snapshot.value.excludedPackages)
        }
    fun countAgain(packageName: String) = viewModelScope.launch { repository.countAgain(packageName); refresh() }
    fun clearHistory() = viewModelScope.launch { repository.clearHistory(); refresh() }
}

