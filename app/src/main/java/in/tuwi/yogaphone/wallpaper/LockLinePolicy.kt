package `in`.tuwi.yogaphone.wallpaper

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Chooses the one line drawn on the lock wallpaper. Pure, so it can be tested without Android. */
object LockLinePolicy {
    const val MAX_INTENTION = 60

    /** Intention set today, else the morning note headline, else the date; allowance left is appended when on. */
    fun line(
        today: LocalDate,
        intention: String?,
        intentionDate: LocalDate?,
        noteHeadline: String?,
        allowanceLeftMinutes: Int?,
        showAllowance: Boolean,
    ): String {
        val base = intention?.trim()?.takeIf { it.isNotEmpty() && intentionDate == today }
            ?: noteHeadline?.trim()?.takeIf { it.isNotEmpty() }
            ?: dateText(today)
        val suffix = if (showAllowance && allowanceLeftMinutes != null) " · ${minutesLeft(allowanceLeftMinutes)}" else ""
        return base + suffix
    }

    fun dateText(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH))

    /** Rounded down to five minutes so the wallpaper is not redrawn for every minute of use. */
    fun minutesLeft(minutes: Int): String {
        val m = minutes.coerceAtLeast(0).let { it - it % 5 }
        return if (m == 0) "limit reached" else "$m min left"
    }

    fun cleanIntention(text: String): String = text.trim().replace(Regex("\\s+"), " ").take(MAX_INTENTION)
}
