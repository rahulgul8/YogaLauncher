package `in`.tuwi.yogaphone.ui

import `in`.tuwi.yogaphone.guard.CounterSound
import `in`.tuwi.yogaphone.guard.GuardStyle

/** Onboarding v4 (docs/plans/onboarding-v4.md). ALLOWANCE and NUDGES appear only after "Customise" on the pace step. */
internal enum class Step { HELLO, WHAT_FOR, MIRROR, PACE, ALLOWANCE, NUDGES, FEEL, BREAKS, YOURS, SWITCH_ON, PROMISE }

internal fun counterStyleName(style: GuardStyle) = when (style) {
    GuardStyle.SIMPLE -> "Simple"
    GuardStyle.FIRE_HEAD -> "Fire head"
    GuardStyle.MONEY_BURNING -> "Money"
    GuardStyle.HEARTBEAT -> "Heartbeat"
    GuardStyle.BRAIN_MELT -> "Brain melt"
}

internal fun counterSoundName(sound: CounterSound) = when (sound) {
    CounterSound.OFF -> "Off"
    CounterSound.SUBTLE -> "Subtle"
    CounterSound.FULL -> "Full"
}

internal fun onboardingSteps(
    previousVersion: Int,
    replay: Boolean,
    customise: Boolean = false,
    breaksAvailable: Boolean = false,
): List<Step> {
    // People who finished an earlier walkthrough get only what's new: what the time is for, and the promise.
    if (previousVersion in 1..3 && !replay) return listOfNotNull(Step.WHAT_FOR, Step.YOURS.takeIf { previousVersion < 3 }, Step.PROMISE)
    return buildList {
        add(Step.HELLO); add(Step.WHAT_FOR); add(Step.MIRROR); add(Step.PACE)
        if (customise) { add(Step.ALLOWANCE); add(Step.NUDGES) }
        add(Step.FEEL)
        if (breaksAvailable) add(Step.BREAKS)
        add(Step.YOURS); add(Step.SWITCH_ON); add(Step.PROMISE)
    }
}

internal fun onboardingAllowancePrefill(averageMinutes: Double, recordedDays: Int): Int {
    if (recordedDays < 3 || !averageMinutes.isFinite()) return 90
    return (kotlin.math.floor(averageMinutes * 0.8 / 15) * 15).coerceIn(30.0, 240.0).toInt()
}

/** One decision instead of six (onboarding v4, screen 4). */
internal enum class Pace(val title: String, val lines: List<String>) {
    GENTLE("Gentle", listOf("A short pause before distracting apps", "Reminders near the end of the day's time", "No limits")),
    BALANCED("Balanced", listOf("A daily allowance from your own average", "Shorts and Reels off", "The pause and reminders")),
    STRONG("Strong", listOf("A tighter allowance", "Shorts and Reels off", "The phone turns grey past your limit")),
}

/** What a pace turns on. Strict mode is only offered (founder decision, 22 Nov 2026), never switched on here. */
internal data class PacePlan(
    val allowanceMinutes: Int?,
    val pause: Boolean,
    val reminders: Boolean,
    val blockShorts: Boolean,
    val greyOverLimit: Boolean,
)

internal fun pacePlan(pace: Pace, averageMinutes: Double, recordedDays: Int): PacePlan = when (pace) {
    Pace.GENTLE -> PacePlan(null, pause = true, reminders = true, blockShorts = false, greyOverLimit = false)
    Pace.BALANCED -> PacePlan(onboardingAllowancePrefill(averageMinutes, recordedDays), pause = true, reminders = true,
        blockShorts = true, greyOverLimit = false)
    Pace.STRONG -> {
        val base = if (recordedDays < 3 || !averageMinutes.isFinite()) 60.0 else averageMinutes * 0.6
        PacePlan((kotlin.math.floor(base / 15) * 15).coerceIn(30.0, 180.0).toInt(), pause = true, reminders = true,
            blockShorts = true, greyOverLimit = true)
    }
}

/** Whole days a year at this daily average (onboarding v4, the year view). */
internal fun daysPerYear(averageMinutesPerDay: Double): Int =
    if (!averageMinutesPerDay.isFinite() || averageMinutesPerDay <= 0) 0 else Math.round(averageMinutesPerDay * 365 / 1440).toInt()

/** The promise line: minutes a day taken back by the allowance against the person's average, rounded to 5. */
internal fun minutesBack(averageMinutesPerDay: Double, allowanceMinutes: Int?): Int? {
    if (allowanceMinutes == null || !averageMinutesPerDay.isFinite()) return null
    val back = averageMinutesPerDay - allowanceMinutes
    return if (back < 5) null else (back / 5).toInt() * 5
}

/** The onboarding break chips: a name and the next such window that starts at least 2 hours from [now]. */
enum class BreakSlot(val label: String, val breakName: String, val day: java.time.DayOfWeek, val startHour: Int, val endHour: Int) {
    SATURDAY_EVENING("Sat 8–11 pm", "Movie night", java.time.DayOfWeek.SATURDAY, 20, 23),
    SUNDAY_AFTERNOON("Sun afternoon", "Sunday afternoon", java.time.DayOfWeek.SUNDAY, 14, 17);

    fun next(now: java.time.ZonedDateTime): Pair<Long, Long> {
        var date = now.toLocalDate().with(java.time.temporal.TemporalAdjusters.nextOrSame(day))
        var start = date.atTime(startHour, 0).atZone(now.zone)
        if (start.isBefore(now.plusHours(2))) { date = date.plusWeeks(1); start = date.atTime(startHour, 0).atZone(now.zone) }
        return start.toInstant().toEpochMilli() to date.atTime(endHour, 0).atZone(now.zone).toInstant().toEpochMilli()
    }
}
