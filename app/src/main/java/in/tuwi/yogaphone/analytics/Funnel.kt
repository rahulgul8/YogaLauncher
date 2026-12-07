package `in`.tuwi.yogaphone.analytics

import java.time.Instant
import java.time.ZoneId

/**
 * The funnel steps Yoga records about its own setup and use (TODO P2).
 *
 * Privacy rules, part of the design:
 * - Each step is recorded once, with only the day since install (0 = the install day). No app names, no usage
 *   numbers, no identifiers, no timestamps.
 * - Steps stay on the phone. Sending is a separate, consented [FunnelSink]; until one exists nothing leaves.
 */
enum class FunnelStep {
    OPENED, ONBOARDING_DONE, USAGE_ACCESS, GUARD_ON, FIRST_BLOCK, DEFAULT_HOME,
    ACTIVE_DAY_1, ACTIVE_WEEK_1, ACTIVE_WEEK_4,
    PAYWALL_SEEN, TRIAL_ENDED, PURCHASED_MONTHLY, PURCHASED_YEARLY, PURCHASED_LIFETIME,
}

/** Steps reached, each with the day since install it was first reached. [unsent] waits for a consented sink. */
data class FunnelRecord(val reached: Map<FunnelStep, Int> = emptyMap(), val unsent: Set<FunnelStep> = emptySet())

object FunnelRules {
    /** Local calendar days between install and now; never negative (clock rollback). */
    fun dayIndex(installedAt: Long, now: Long, zone: ZoneId): Int {
        val start = Instant.ofEpochMilli(installedAt).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return (today.toEpochDay() - start.toEpochDay()).coerceAtLeast(0).toInt()
    }

    /** The retention steps an active session on [day] reaches: day 1 exactly, then days 7–13 and 28–34. */
    fun activeSteps(day: Int): List<FunnelStep> = buildList {
        if (day == 1) add(FunnelStep.ACTIVE_DAY_1)
        if (day in 7..13) add(FunnelStep.ACTIVE_WEEK_1)
        if (day in 28..34) add(FunnelStep.ACTIVE_WEEK_4)
    }

    /** Records [step] once; returns null when it was already reached, so callers can skip the write. */
    fun mark(record: FunnelRecord, step: FunnelStep, day: Int): FunnelRecord? =
        if (step in record.reached) null
        else FunnelRecord(record.reached + (step to day.coerceAtLeast(0)), record.unsent + step)

    /** After a sink accepted [sent], they are no longer waiting. */
    fun acknowledge(record: FunnelRecord, sent: Set<FunnelStep>): FunnelRecord = record.copy(unsent = record.unsent - sent)

    fun encode(record: FunnelRecord): String = record.reached.entries.sortedBy { it.key.ordinal }
        .joinToString(",") { (step, day) -> "${step.name}:$day${if (step in record.unsent) "*" else ""}" }

    /** Unknown step names (from a newer or older version) are dropped, never fatal. */
    fun decode(text: String?): FunnelRecord {
        if (text.isNullOrBlank()) return FunnelRecord()
        val reached = mutableMapOf<FunnelStep, Int>()
        val unsent = mutableSetOf<FunnelStep>()
        text.split(',').forEach { part ->
            val name = part.substringBefore(':')
            val rest = part.substringAfter(':', "")
            val step = FunnelStep.entries.firstOrNull { it.name == name } ?: return@forEach
            val day = rest.removeSuffix("*").toIntOrNull() ?: return@forEach
            reached[step] = day
            if (rest.endsWith("*")) unsent += step
        }
        return FunnelRecord(reached, unsent)
    }
}
