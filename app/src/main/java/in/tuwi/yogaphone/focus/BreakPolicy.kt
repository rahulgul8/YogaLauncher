package `in`.tuwi.yogaphone.focus

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class BreakWindow(
    val id: Long = 0,
    val startMillis: Long,
    val endMillis: Long,
    val apps: Set<String>? = null,
    val includeShorts: Boolean = false,
    val createdAt: Long,
    val endedEarlyAt: Long? = null,
) {
    val effectiveEndMillis: Long get() = minOf(endMillis, endedEarlyAt ?: Long.MAX_VALUE)
}

enum class BreakViolation { LEAD_TIME, DURATION, WEEKLY_QUOTA, OVERLAP, EMPTY_APPS }

data class BreakValidation(val violations: Set<BreakViolation>) {
    val allowed: Boolean get() = violations.isEmpty()
}

enum class BreakChange { FREE, NEEDS_RESISTANCE }

/** Pure planned-break rules. Android and Room stay outside this file so every boundary is unit-testable. */
object BreakPolicy {
    const val MIN_LEAD_MILLIS = 2 * 60 * 60_000L
    const val MAX_DURATION_MILLIS = 4 * 60 * 60_000L
    const val FREE_BREAKS_PER_WEEK = 2

    fun validate(
        candidate: BreakWindow,
        existing: List<BreakWindow>,
        pro: Boolean,
        zone: ZoneId = ZoneId.systemDefault(),
    ): BreakValidation {
        val violations = mutableSetOf<BreakViolation>()
        if (candidate.startMillis - candidate.createdAt < MIN_LEAD_MILLIS) violations += BreakViolation.LEAD_TIME
        if (candidate.endMillis <= candidate.startMillis ||
            candidate.endMillis - candidate.startMillis > MAX_DURATION_MILLIS) violations += BreakViolation.DURATION
        if (candidate.apps != null && candidate.apps.isEmpty()) violations += BreakViolation.EMPTY_APPS

        val others = existing.filter { it.id != candidate.id && it.effectiveEndMillis > it.startMillis }
        if (others.any { candidate.startMillis < it.effectiveEndMillis && candidate.endMillis > it.startMillis }) {
            violations += BreakViolation.OVERLAP
        }
        if (!pro) {
            val (weekStart, weekEnd) = weekBounds(candidate.startMillis, zone)
            if (others.count { it.startMillis in weekStart until weekEnd } >= FREE_BREAKS_PER_WEEK) {
                violations += BreakViolation.WEEKLY_QUOTA
            }
        }
        return BreakValidation(violations)
    }

    fun change(previous: BreakWindow, next: BreakWindow): BreakChange {
        val longer = next.endMillis > previous.endMillis
        val moreApps = when {
            previous.apps == null -> false
            next.apps == null -> true
            else -> next.apps.any { it !in previous.apps }
        }
        val moreSurfaces = !previous.includeShorts && next.includeShorts
        return if (longer || moreApps || moreSurfaces) BreakChange.NEEDS_RESISTANCE else BreakChange.FREE
    }

    fun weekBounds(epochMillis: Long, zone: ZoneId): Pair<Long, Long> {
        val day = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        val monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val start = monday.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = monday.plusWeeks(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }
}
