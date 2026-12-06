package `in`.tuwi.yogaphone.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.time.LocalDate
import java.time.ZoneId

object UsageAccess {
    fun granted(context: Context): Boolean = runCatching {
        val ops = context.getSystemService(AppOpsManager::class.java)
        val mode = if (Build.VERSION.SDK_INT >= 29) ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        else @Suppress("DEPRECATION") ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    fun openSettings(context: Context) {
        val specific = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:${context.packageName}"))
        if (runCatching { context.startActivity(specific.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
        runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

/** One local day: per-app foreground milliseconds, the same split by hour (0..23), and unlock count. */
data class DayUsage(val totals: Map<String, Long>, val hours: Map<Int, Map<String, Long>>, val unlocks: Int)

class AndroidUsageReader(private val context: Context) {
    private fun excludedPackages(additional: Set<String> = emptySet()): Set<String> {
        val homes = context.packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0
        ).map { it.activityInfo.packageName }
        return homes.toSet() + context.packageName + NON_USER_PACKAGES + additional
    }
    /** Null means access/data unavailable; it must never be represented as zero usage. */
    fun read(date: LocalDate, now: Long = System.currentTimeMillis()): Map<String, Long>? =
        readDay(date, now)?.totals

    /** Per-package totals for the day, plus per-hour per-package totals (hour 0..23, local time). */
    fun readDay(date: LocalDate, now: Long = System.currentTimeMillis(), excludedPackages: Set<String> = emptySet()): DayUsage? {
        if (!UsageAccess.granted(context)) return null
        val zone = ZoneId.systemDefault()
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = minOf(date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(), now)
        return runCatching {
            val source = context.getSystemService(UsageStatsManager::class.java)
                .queryEvents(usageEventQueryStart(date, zone), end) ?: return null
            val events = mutableListOf<ForegroundEvent>()
            var unlocks = 0
            val event = UsageEvents.Event()
            while (source.hasNextEvent()) {
                source.getNextEvent(event)
                val type = when {
                    event.eventType == UsageEvents.Event.SCREEN_NON_INTERACTIVE -> ForegroundEvent.Type.SCREEN_OFF
                    event.eventType == UsageEvents.Event.SCREEN_INTERACTIVE -> ForegroundEvent.Type.SCREEN_ON
                    Build.VERSION.SDK_INT >= 28 && event.eventType == UsageEvents.Event.KEYGUARD_SHOWN -> ForegroundEvent.Type.LOCKED
                    Build.VERSION.SDK_INT >= 28 && event.eventType == UsageEvents.Event.KEYGUARD_HIDDEN -> ForegroundEvent.Type.UNLOCKED
                    event.eventType == UsageEvents.Event.DEVICE_SHUTDOWN -> ForegroundEvent.Type.SHUTDOWN
                    Build.VERSION.SDK_INT >= 29 && event.eventType == UsageEvents.Event.ACTIVITY_STOPPED -> ForegroundEvent.Type.STOPPED
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND -> ForegroundEvent.Type.RESUMED // Same values as ACTIVITY_RESUMED/PAUSED on 29+.
                    event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND -> ForegroundEvent.Type.PAUSED
                    else -> null
                }
                // KEYGUARD_HIDDEN (API 28+) marks the phone being unlocked.
                if (Build.VERSION.SDK_INT >= 28 && event.eventType == UsageEvents.Event.KEYGUARD_HIDDEN &&
                    event.timeStamp in start until end) unlocks++
                if (type != null) events += ForegroundEvent(event.packageName.orEmpty(), event.timeStamp, type, event.className)
            }
            // An empty event feed can mean a locked user or expired retention. Preserve prior aggregates.
            if (events.isEmpty()) return null
            val calculator = UsageCalculator(context.packageName)
            val excluded = excludedPackages(excludedPackages)
            val windows = localHourWindows(date, zone)
            val hours = (0..23).associateWith { hour ->
                // Repeated DST hours are merged under the same clock-hour label; skipped hours remain empty.
                val combined = mutableMapOf<String, Long>()
                windows.filter { it.hour == hour && it.start < end }.forEach { window ->
                    calculator.calculate(events, window.start, minOf(window.end, end), now).forEach { (pkg, millis) ->
                        combined[pkg] = (combined[pkg] ?: 0L) + millis
                    }
                }
                excludeUsagePackages(combined, excluded)
            }
            DayUsage(excludeUsagePackages(calculator.calculate(events, start, end, now), excluded), hours, unlocks)
        }.getOrNull()
    }

    /** Opens, the longest stretch and the first pickup for [date]. Read live: events are kept by Android for about a week. */
    fun readMoments(date: LocalDate, now: Long = System.currentTimeMillis(), excludedPackages: Set<String> = emptySet()): UsageMoments? {
        if (!UsageAccess.granted(context)) return null
        val zone = ZoneId.systemDefault()
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = minOf(date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(), now)
        if (end <= start) return null
        return runCatching {
            // From an hour before midnight, so a stretch already running at midnight has its app.
            val source = context.getSystemService(UsageStatsManager::class.java).queryEvents(start - 3_600_000, end) ?: return null
            val events = mutableListOf<ForegroundEvent>()
            val event = UsageEvents.Event()
            while (source.hasNextEvent()) {
                source.getNextEvent(event)
                val type = when {
                    event.eventType == UsageEvents.Event.SCREEN_NON_INTERACTIVE -> ForegroundEvent.Type.SCREEN_OFF
                    event.eventType == UsageEvents.Event.SCREEN_INTERACTIVE -> ForegroundEvent.Type.SCREEN_ON
                    Build.VERSION.SDK_INT >= 28 && event.eventType == UsageEvents.Event.KEYGUARD_SHOWN -> ForegroundEvent.Type.LOCKED
                    Build.VERSION.SDK_INT >= 28 && event.eventType == UsageEvents.Event.KEYGUARD_HIDDEN -> ForegroundEvent.Type.UNLOCKED
                    event.eventType == UsageEvents.Event.DEVICE_SHUTDOWN -> ForegroundEvent.Type.SHUTDOWN
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND -> ForegroundEvent.Type.RESUMED
                    else -> null
                }
                if (type != null) events += ForegroundEvent(event.packageName.orEmpty(), event.timeStamp, type, event.className)
            }
            UsageMoments.from(events, start, end, excludedPackages(excludedPackages), now)
        }.getOrNull()
    }
}

internal fun <T> excludeUsagePackages(values: Map<String, T>, excluded: Set<String>): Map<String, T> =
    values.filterKeys { it.isNotBlank() && it !in excluded }

internal val NON_USER_PACKAGES = setOf("android", "com.android.systemui")
