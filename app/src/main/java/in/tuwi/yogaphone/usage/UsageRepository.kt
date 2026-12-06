package `in`.tuwi.yogaphone.usage

import `in`.tuwi.yogaphone.pro.*
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import androidx.room.withTransaction
import `in`.tuwi.yogaphone.data.db.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import `in`.tuwi.yogaphone.guard.LearningDetector

data class UsageSnapshot(
    val date: LocalDate = LocalDate.now(),
    val access: Boolean = false,
    val available: Boolean = false,
    val today: List<UsageAggregateEntity> = emptyList(),
    val week: List<UsageAggregateEntity> = emptyList(),
    /** Learning-exempt versions used by allowances; raw [today]/[week] remain the all-app truth. */
    val countedToday: List<UsageAggregateEntity>? = null,
    val countedWeek: List<UsageAggregateEntity>? = null,
    val knownDays: Set<String> = emptySet(),
    val excludedPackages: Set<String> = emptySet(),
    /** Removable defaults; immutable home/system exclusions are intentionally omitted. */
    val defaultExcludedPackages: Set<String> = emptySet(),
    val essentialPackages: Set<String> = emptySet(),
    val evaluation: RuleEvaluation = RuleEvaluation(emptyList(), null),
    val categoryOf: Map<String, String> = emptyMap(),
    val appLabels: Map<String, String> = emptyMap(),
    val unlocksToday: Int? = null,
    val learningSecondsToday: Long = 0,
    val learningSecondsWeek: Long = 0,
    val error: String? = null,
) {
    fun allowanceToday(): List<UsageAggregateEntity> = countedToday ?: today
    fun allowanceWeek(): List<UsageAggregateEntity> = countedWeek ?: week
}

class UsageRepository(private val context: Context, private val database: YogaDatabase, val prefs: UsagePrefs) {
    private val reader = AndroidUsageReader(context)
    private val classifier = AppClassifier(context)
    private val dao = database.usageDao()
    // Shared by UI, workers and snooze receiver: no duplicate check/post race.
    private val mutex = Mutex()
    val rules = dao.observeRules()

    private companion object { const val ACCOUNTING_VERSION = 1 }

    private fun systemExcludedPackages(): Set<String> = context.packageManager.queryIntentActivities(
        android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_HOME), 0
    ).map { it.activityInfo.packageName }.toSet() + context.packageName + NON_USER_PACKAGES

    private fun resolvedAlarmPackages(): Set<String> = listOf(AlarmClock.ACTION_SHOW_ALARMS, AlarmClock.ACTION_SET_ALARM)
        .flatMap { action -> context.packageManager.queryIntentActivities(Intent(action), 0) }
        .mapTo(mutableSetOf()) { it.activityInfo.packageName }

    private fun labelOf(pkg: String): String = runCatching {
        context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg, 0)).toString()
    }.getOrElse { "App" }

    private suspend fun collect(date: LocalDate, p: UsagePreferences, excluded: Set<String>): List<UsageAggregateEntity>? {
        val day = reader.readDay(date, excludedPackages = excluded) ?: return null
        val usage = day.totals
        val hourly = day.hours
        val classifications = usage.keys.associateWith { pkg ->
            classifier.classify(pkg, database.appEntryDao().get(pkg))
        }
        val eligiblePackages = classifications.filterValues { classification ->
            !classification.essential && (p.counts == AllowanceCounts.ALL_EXCEPT_ESSENTIAL || classification.distracting)
        }.keys
        val minutes = allocateUsageMinutes(usage, eligiblePackages)
        val rows = usage.keys.map { pkg ->
            UsageAggregateEntity(date.toString(), pkg, minutes[pkg] ?: 0L, pkg in eligiblePackages)
        }
        val eligible = rows.filter { it.eligible }.map { it.packageName }.toSet()
        val hourRows = hourly.map { (hour, perApp) ->
            UsageHourEntity(date.toString(), hour, roundedMinutes(perApp.filterKeys { it in eligible }.values.sum()))
        }
        database.withTransaction {
            dao.clearDate(date.toString())
            dao.clearHours(date.toString())
            dao.saveHours(hourRows)
            dao.saveAggregates(rows)
            dao.saveDay(UsageDayEntity(date.toString(), System.currentTimeMillis(), day.unlocks))
        }
        return rows
    }

    suspend fun check(archiveYesterday: Boolean = false): UsageSnapshot = withContext(Dispatchers.IO) {
        mutex.withLock {
            val today = LocalDate.now(ZoneId.systemDefault())
            val systemExcluded = systemExcludedPackages()
            val defaults = defaultExclusions(resolvedAlarmPackages(), context.packageName)
            val persistedExcluded = prefs.applyDefaultExclusions(defaults)
            val excluded = systemExcluded + persistedExcluded
            val editableDefaults = defaults - systemExcluded
            val defaultLabels = editableDefaults.mapNotNull { pkg ->
                runCatching { pkg to context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg, 0)).toString() }
                    .getOrNull()
            }.toMap()
            if (!UsageAccess.granted(context)) {
                UsageNotifications(context).cancelAll()
                return@withLock UsageSnapshot(date = today, excludedPackages = excluded,
                    defaultExcludedPackages = editableDefaults, appLabels = defaultLabels)
            }
            val app = context.applicationContext as `in`.tuwi.yogaphone.YogaApplication
            if (!app.insightsRepository.preferences.first().usageTracking) {
                UsageNotifications(context).cancelAll()
                return@withLock UsageSnapshot(date = today, access = true, excludedPackages = excluded,
                    defaultExcludedPackages = editableDefaults, appLabels = defaultLabels,
                    error = "Usage measuring is off in Privacy and data.")
            }
            val pro = app.proRepository.current()
            val learningAllowed = ProGate.allows(ProFeature.LEARNING_VIDEOS, pro)
            val learningTotals = if (learningAllowed) app.learningPrefs.dailyTotals.first() else emptyMap()
            val saved = prefs.preferences.first()
            val p = if (ProGate.allows(ProFeature.REMINDERS, pro)) saved else saved.copy(reminders = false, timeValueEnabled = false)
            // Existing rows used per-app rounding. Re-read the visible week once after this accounting fix;
            // unavailable/expired days preserve their old rows because collect(null) never clears them.
            if (prefs.accountingVersion() < ACCOUNTING_VERSION) {
                val knownDates = dao.days(today.minusDays(6).toString(), today.minusDays(1).toString())
                    .mapTo(mutableSetOf()) { LocalDate.parse(it.date) }
                val complete = usageBackfillDates(today).filter { it in knownDates }.all { date -> collect(date, p, excluded) != null }
                if (complete) prefs.markAccountingVersion(ACCOUNTING_VERSION)
            }
            if (archiveYesterday) { collect(today.minusDays(1), p, excluded); runCatching { app.insightsRepository.prune() } }
            val rows = collect(today, p, excluded)
            val weekStart = today.minusDays(6).toString()
            val week = dao.aggregates(weekStart, today.toString()).filterNot { it.packageName in excluded }
            val visibleRows = rows.orEmpty().filterNot { it.packageName in excluded }
            val countedWeek = applyLearningExemption(week, learningTotals, learningAllowed)
            val countedRows = applyLearningExemption(visibleRows, learningTotals, learningAllowed)
            val known = dao.days(weekStart, today.toString()).map { it.date }.toSet()
            val essential = (week.map { it.packageName }.toSet() + classifier.mandatoryEssential()).filter {
                classifier.classify(it, database.appEntryDao().get(it)).essential
            }.toSet()
            val organize = (context.applicationContext as `in`.tuwi.yogaphone.YogaApplication).organizeRepository
            val categoryOf = week.map { it.packageName }.toSet().associateWith { pkg ->
                organize.categoryOf(pkg, "", database.appEntryDao().get(pkg))
            }
            val savedRules = dao.rules()
            val freeIds = freeQuota(savedRules.filter { it.enabled }.map { it.id }, 1)
            val activeRules = if (ProGate.allows(ProFeature.EXTRA_ALLOWANCES, pro)) savedRules else savedRules.filter { it.id in freeIds }
            val evaluation = RuleEvaluator().evaluate(activeRules.map { it.toRule() },
                countedRows.filter { it.eligible }.associate { it.packageName to it.foregroundMinutes },
                countedRows.filterNot { it.packageName in essential }.associate { it.packageName to it.foregroundMinutes },
                categoryOf)
            if (rows != null) {
                val quiet = (context.applicationContext as `in`.tuwi.yogaphone.YogaApplication).quietRepository
                runCatching {
                    quiet.recordOverLimit(evaluation.overall?.state == RuleState.OVER)
                    quiet.reconcileGreyscale()
                }
            }
            if (!ProGate.allows(ProFeature.REMINDERS, pro)) UsageNotifications(context).cancelAll()
            else if (rows != null) UsageNotifications(context).check(today.toString(), evaluation, p, prefs)
            else UsageNotifications(context).cancelOngoing()
            val unlocksToday = dao.days(today.toString(), today.toString()).firstOrNull()?.unlocks
            val labels = week.map { it.packageName }.toSet().associateWith(::labelOf) + defaultLabels
            val learningToday = learningTotals["$today|${LearningDetector.YOUTUBE_PACKAGE}"] ?: 0L
            val learningWeek = learningTotals.filterKeys { key -> key.substringBefore('|') in weekStart..today.toString() }.values.sum()
            UsageSnapshot(
                date = today,
                access = true,
                available = rows != null,
                today = visibleRows,
                week = week,
                countedToday = countedRows,
                countedWeek = countedWeek,
                knownDays = known,
                excludedPackages = excluded,
                defaultExcludedPackages = editableDefaults,
                essentialPackages = essential,
                evaluation = evaluation,
                categoryOf = categoryOf,
                appLabels = labels,
                unlocksToday = unlocksToday,
                learningSecondsToday = learningToday,
                learningSecondsWeek = learningWeek,
                error = if (rows == null) "Android usage data is not available yet. Try again after using an app." else null,
            )
        }
    }

    suspend fun snoozeToday() = mutex.withLock {
        prefs.snooze(LocalDate.now(ZoneId.systemDefault()).toString())
        UsageNotifications(context).cancelOngoing()
    }
    suspend fun saveRule(packageName: String?, minutes: Int?) {
        val id = packageName?.let { "app:$it" } ?: "total"
        if (minutes == null) dao.removeRule(id)
        else dao.saveRule(UsageRuleEntity(id, if (packageName == null) "TOTAL" else "APP", packageName,
            minutes.coerceIn(15, 480) / 15 * 15, prefs.preferences.first().warnAtPercent))
    }
    /** Restore the complete saved rule for introduction Undo, including disabled state and warning threshold. */
    suspend fun restoreTotalRule(previous: UsageRuleEntity?) {
        if (previous == null) dao.removeRule("total") else dao.saveRule(previous)
    }
    suspend fun saveCategoryRule(categoryId: String, minutes: Int?) {
        val id = "category:$categoryId"
        if (minutes == null) dao.removeRule(id)
        else dao.saveRule(UsageRuleEntity(id, "CATEGORY", categoryId, minutes.coerceIn(15, 480) / 15 * 15,
            prefs.preferences.first().warnAtPercent))
    }
    suspend fun setThreshold(value: Int) {
        prefs.update { it.copy(warnAtPercent = value) }
        database.withTransaction { dao.rules().forEach { dao.saveRule(it.copy(warnAtPercent = value)) } }
    }
    suspend fun classify(packageName: String, essential: Boolean, distracting: Boolean) {
        val old = database.appEntryDao().get(packageName) ?: AppEntryEntity(packageName)
        database.appEntryDao().upsert(old.copy(isEssential = essential, isDistracting = distracting && !essential, userClassified = true))
    }
    suspend fun countAgain(packageName: String) = prefs.countAgain(packageName)
    suspend fun clearHistory() = mutex.withLock {
        database.withTransaction { dao.clearHistory(); dao.clearDays(); dao.clearAllHours() }
        (context.applicationContext as `in`.tuwi.yogaphone.YogaApplication).learningPrefs.clearHistory()
    }
}
