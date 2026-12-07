package `in`.tuwi.yogaphone.nine

import java.time.LocalDate
import java.time.LocalTime

/** What leaves the phone for a kept night, and nothing else (ADR 0022). */
data class NineReport(val date: LocalDate, val city: String)

/**
 * The only way out. None is installed until the founder approves the endpoint.
 * An implementation must send at a random moment after the window, never right at its end.
 */
interface NineSink {
    suspend fun join(report: NineReport): Boolean
    suspend fun count(date: LocalDate, city: String): Int?
}

/** An unlock, or the screen going off. */
data class ScreenChange(val at: LocalTime, val unlocked: Boolean)

enum class NinePhase { QUIET, INVITE, RUNNING, OVER }

/** Nine phone-down minutes from 9:09 pm. */
object NineNine {
    val INVITE_FROM: LocalTime = LocalTime.of(20, 0)
    val START: LocalTime = LocalTime.of(21, 9)
    val END: LocalTime = LocalTime.of(21, 18)
    private const val GRACE_SECONDS = 60L
    /** Smaller counts are not shown: no invented or rounded-up company. */
    const val MIN_SHOWN = 20

    val cities = listOf("Ahmedabad", "Bengaluru", "Chennai", "Delhi", "Hyderabad", "Jaipur", "Kochi",
        "Kolkata", "Lucknow", "Mumbai", "Pune", "Somewhere else")

    fun key(city: String): String = city.lowercase().replace(' ', '_')

    fun phase(now: LocalTime): NinePhase = when {
        now < INVITE_FROM -> NinePhase.QUIET
        now < START -> NinePhase.INVITE
        now < END -> NinePhase.RUNNING
        else -> NinePhase.OVER
    }

    /**
     * Kept: no unlock during the window, and a phone still in use at 9:09 is put down within a minute.
     * [changes] are one day's, oldest first. With none at all there is no evidence, so nothing is claimed.
     */
    fun kept(changes: List<ScreenChange>): Boolean {
        if (changes.isEmpty()) return false
        if (changes.any { it.unlocked && it.at >= START && it.at < END }) return false
        val inUseAtStart = changes.lastOrNull { it.at < START }?.unlocked == true
        val putDownBy = START.plusSeconds(GRACE_SECONDS)
        return !inUseAtStart || changes.any { !it.unlocked && it.at >= START && it.at <= putDownBy }
    }

    fun shown(count: Int?): Int? = count?.takeIf { it >= MIN_SHOWN }
}
