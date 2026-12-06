package `in`.tuwi.yogaphone.focus

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import `in`.tuwi.yogaphone.resist.ResistanceLadder

private const val MINUTE_MS = 60_000L

/**
 * Timebox timing. A running timebox has [endAt]; a paused one keeps [pausedRemainingMs] instead,
 * so pausing never needs to remember how long it was paused.
 */
data class TimeboxClock(val endAt: Long, val pausedRemainingMs: Long?) {
    val isPaused: Boolean get() = pausedRemainingMs != null

    fun remainingMs(now: Long): Long = (pausedRemainingMs ?: (endAt - now)).coerceAtLeast(0)
    fun pause(now: Long): TimeboxClock = if (isPaused) this else TimeboxClock(endAt, remainingMs(now))
    fun resume(now: Long): TimeboxClock = pausedRemainingMs?.let { TimeboxClock(now + it, null) } ?: this

    /** Extending a finished timebox restarts the countdown from now. */
    fun extend(minutes: Int, now: Long): TimeboxClock {
        val add = minutes * MINUTE_MS
        return when {
            pausedRemainingMs != null -> copy(pausedRemainingMs = pausedRemainingMs + add)
            endAt <= now -> TimeboxClock(now + add, null)
            else -> copy(endAt = endAt + add)
        }
    }

    companion object {
        fun start(minutes: Int, now: Long) = TimeboxClock(now + minutes * MINUTE_MS, null)
    }
}

/** A recurring focus window. When [end] is not after [start] the window runs past midnight. */
data class FocusWindow(
    val id: Long,
    val name: String,
    val days: Set<DayOfWeek>,
    val start: LocalTime,
    val end: LocalTime,
    val enabled: Boolean = true,
)

data class ScheduledSpan(val window: FocusWindow, val start: Instant, val end: Instant)

object ScheduleEvaluator {
    /** Every occurrence of [window] whose start falls on a day in [from]..[to] (inclusive), in [zone]. */
    fun occurrences(window: FocusWindow, from: LocalDate, to: LocalDate, zone: ZoneId): List<ScheduledSpan> {
        if (!window.enabled || window.days.isEmpty() || window.start == window.end) return emptyList()
        val spans = mutableListOf<ScheduledSpan>()
        var day = from
        while (!day.isAfter(to)) {
            if (day.dayOfWeek in window.days) {
                val endDay = if (window.end.isAfter(window.start)) day else day.plusDays(1)
                // ZonedDateTime.of moves times inside a DST gap forward, and picks the earlier offset in an overlap.
                val start = ZonedDateTime.of(day, window.start, zone).toInstant()
                val end = ZonedDateTime.of(endDay, window.end, zone).toInstant()
                if (end.isAfter(start)) spans += ScheduledSpan(window, start, end)
            }
            day = day.plusDays(1)
        }
        return spans
    }

    /** The span active at [at], preferring the one that ends last when windows overlap. */
    fun activeAt(windows: List<FocusWindow>, at: Instant, zone: ZoneId): ScheduledSpan? {
        val today = at.atZone(zone).toLocalDate()
        return windows.flatMap { occurrences(it, today.minusDays(1), today, zone) }
            .filter { !it.start.isAfter(at) && it.end.isAfter(at) }
            .maxByOrNull { it.end }
    }

    /** The next instant strictly after [at] when any window starts or ends, within the coming 8 days. */
    fun nextTransition(windows: List<FocusWindow>, at: Instant, zone: ZoneId): Instant? {
        val today = at.atZone(zone).toLocalDate()
        return windows.flatMap { occurrences(it, today.minusDays(1), today.plusDays(8), zone) }
            .flatMap { listOf(it.start, it.end) }
            .filter { it.isAfter(at) }
            .minOrNull()
    }
}

object StreakCalculator {
    /**
     * Consecutive days with at least one completed session, ending today, or ending yesterday when
     * nothing has been completed yet today (a streak is not broken until the day is over).
     */
    fun streak(completedDays: Set<LocalDate>, today: LocalDate): Int {
        var day = if (today in completedDays) today else today.minusDays(1)
        var count = 0
        while (day in completedDays) { count++; day = day.minusDays(1) }
        return count
    }
}

object DelayGate {
    /** True when the mindful pause should be shown, given when the user last chose to continue to this app. */
    fun shouldPause(lastContinuedAt: Long?, now: Long, dontAskMinutes: Int): Boolean {
        if (lastContinuedAt == null || dontAskMinutes <= 0) return true
        val elapsed = now - lastContinuedAt
        return elapsed < 0 || elapsed >= dontAskMinutes * MINUTE_MS
    }

    fun encode(continued: Map<String, Long>): Set<String> = continued.map { (pkg, at) -> "$pkg|$at" }.toSet()
    fun decode(raw: Set<String>): Map<String, Long> = raw.mapNotNull { entry ->
        val split = entry.lastIndexOf('|')
        if (split <= 0) return@mapNotNull null
        entry.substring(split + 1).toLongOrNull()?.let { entry.substring(0, split) to it }
    }.toMap()

    /** Drops entries older than a day so the stored set stays small. */
    fun record(continued: Map<String, Long>, packageName: String, now: Long): Map<String, Long> =
        continued.filterValues { now - it < 24 * 60 * MINUTE_MS } + (packageName to now)
}

/** Pure persistence and selection rules for a mindful-pause pass. */
object PausePassGate {
    fun isActive(until: Long?, now: Long): Boolean = until != null && until > now

    fun encode(passes: Map<String, Long>): Set<String> =
        passes.map { (pkg, until) -> "$pkg|$until" }.toSet()

    fun decode(raw: Set<String>): Map<String, Long> = raw.mapNotNull { entry ->
        val split = entry.lastIndexOf('|')
        if (split <= 0) return@mapNotNull null
        entry.substring(split + 1).toLongOrNull()?.let { entry.substring(0, split) to it }
    }.toMap()

    fun active(passes: Map<String, Long>, now: Long): Map<String, Long> =
        passes.filterValues { it > now }

    fun record(passes: Map<String, Long>, packageName: String, until: Long, now: Long): Map<String, Long> =
        active(passes, now) + (packageName to until)

    /** The saved per-app choice wins; the old global setting is only a first-use migration fallback. */
    fun preselect(lastMinutes: Int?, legacyMinutes: Int, choices: List<Int>): Int =
        ResistanceLadder.preselect(lastMinutes ?: legacyMinutes, choices)
}

/**
 * A mindful-pause pass. Counted passes are minutes of foreground use (minimise and come back, the rest is
 * still there) with an outer cap; wall-clock passes are the old behaviour, used when nothing can count use.
 */
data class PausePass(val budgetMs: Long, val usedMs: Long, val expiresAt: Long, val counted: Boolean) {
    fun isActive(now: Long): Boolean = now < expiresAt && (!counted || usedMs < budgetMs)
    fun remainingMs(now: Long): Long {
        val clock = (expiresAt - now).coerceAtLeast(0)
        return if (counted) minOf(clock, (budgetMs - usedMs).coerceAtLeast(0)) else clock
    }
    fun withUsage(deltaMs: Long): PausePass =
        if (!counted || deltaMs <= 0) this else copy(usedMs = minOf(budgetMs, usedMs + deltaMs))
}

object PausePassBudget {
    private const val MIN_CAP_MS = 60 * 60_000L

    fun grant(minutes: Int, now: Long, counted: Boolean, endOfDay: Long): PausePass {
        val budget = minutes * 60_000L
        if (!counted) return PausePass(budget, 0, now + budget, false)
        val cap = maxOf(minOf(now + maxOf(3 * budget, MIN_CAP_MS), endOfDay), now + budget)
        return PausePass(budget, 0, cap, true)
    }

    /** Foreground time to add for one tick; clock jumps and long gaps (the app was not really watched) count as nothing. */
    fun usageDelta(previousTickAt: Long?, now: Long): Long {
        val gap = if (previousTickAt == null) 0L else now - previousTickAt
        return if (gap in 1..MAX_TICK_GAP_MS) gap else 0L
    }
    const val MAX_TICK_GAP_MS = 2 * 60_000L

    /** Entries are `pkg|budget|used|expiresAt|C` or, from older versions, `pkg|until` (a wall-clock pass). */
    fun encode(passes: Map<String, PausePass>): Set<String> = passes.map { (pkg, p) ->
        "$pkg|${p.budgetMs}|${p.usedMs}|${p.expiresAt}|${if (p.counted) "C" else "W"}"
    }.toSet()

    fun decode(raw: Set<String>): Map<String, PausePass> = raw.mapNotNull { entry ->
        val parts = entry.split('|')
        val pkg = parts.firstOrNull()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        when (parts.size) {
            2 -> parts[1].toLongOrNull()?.let { pkg to PausePass(0, 0, it, false) }
            5 -> {
                val b = parts[1].toLongOrNull(); val u = parts[2].toLongOrNull(); val e = parts[3].toLongOrNull()
                if (b == null || u == null || e == null) null else pkg to PausePass(b, u, e, parts[4] == "C")
            }
            else -> null
        }
    }.toMap()

    fun active(passes: Map<String, PausePass>, now: Long): Map<String, PausePass> = passes.filterValues { it.isActive(now) }
}

/** What the on-screen time-left timer shows, as pure decisions so they can be tested. */
object PassTimerFormat {
    fun text(remainingMs: Long): String {
        val ms = remainingMs.coerceAtLeast(0)
        if (ms <= 10_000) return "0:%02d".format((ms + 999) / 1000)
        if (ms < 60_000) return "${(ms + 999) / 1000} s left"
        return "${(ms + 59_999) / 60_000} min left"
    }
    /** 0 = calm, 1 = fully warm; eases in over the last 20% of the budget. */
    fun warmth(remainingMs: Long, budgetMs: Long): Float {
        if (budgetMs <= 0) return 1f
        val fraction = remainingMs.toFloat() / budgetMs
        return ((0.2f - fraction) / 0.2f).coerceIn(0f, 1f)
    }
    fun pulsing(remainingMs: Long): Boolean = remainingMs in 1..120_000
    fun progress(remainingMs: Long, budgetMs: Long): Float =
        if (budgetMs <= 0) 0f else (remainingMs.toFloat() / budgetMs).coerceIn(0f, 1f)
}

/** Newest first, case-insensitively de-duplicated, capped (default 3). */
fun updateRecentList(current: List<String>, entry: String, cap: Int = 3): List<String> {
    val clean = entry.trim()
    if (clean.isEmpty()) return current.take(cap)
    return (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) }).take(cap)
}

fun formatMinutesLeft(remainingMs: Long): String {
    val minutes = (remainingMs + MINUTE_MS - 1) / MINUTE_MS
    return if (minutes >= 60) "${minutes / 60} h ${minutes % 60} min left" else "$minutes min left"
}
