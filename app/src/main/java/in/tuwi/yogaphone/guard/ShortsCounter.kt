package `in`.tuwi.yogaphone.guard

import java.time.Instant
import java.time.ZoneId

/** Counts distinct, allowed short-video items. Fingerprints never leave this in-memory object. */
class ShortsCounter(
    initialDaily: GuardDaily = GuardDaily(),
    private val hourAt: (Long) -> Int = { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).hour },
) {
    var daily: GuardDaily = initialDaily
        private set

    private var previousSurface: GuardSurface? = null
    private val fingerprints = mutableMapOf<GuardSurface, String>()
    private val lastCountAt = mutableMapOf<GuardSurface, Long>()

    /** Returns true only when this allowed observation adds one watched item. */
    fun evaluate(surface: GuardSurface?, fingerprint: String, nowMillis: Long, date: String): Boolean {
        resetFor(date)
        if (surface == null) {
            previousSurface = null
            return false
        }
        val entered = previousSurface != surface
        previousSurface = surface
        if (fingerprint.isBlank()) return false
        val changed = fingerprints[surface] != fingerprint
        if (!entered && !changed) return false

        // Remember rapid changes so a transient item is not counted later without another event.
        fingerprints[surface] = fingerprint
        if (lastCountAt[surface]?.let { nowMillis - it < MIN_INTERVAL_MILLIS } == true) return false

        lastCountAt[surface] = nowMillis
        val hour = hourAt(nowMillis).coerceIn(0, 23)
        daily = daily.copy(
            watched = daily.watched + (surface to ((daily.watched[surface] ?: 0) + 1)),
            watchedByHour = daily.watchedByHour + (hour to ((daily.watchedByHour[hour] ?: 0) + 1)),
        )
        return true
    }

    /** A blocked tick is observed without retaining its fingerprint or incrementing any count. */
    fun blocked(surface: GuardSurface?, date: String) {
        resetFor(date)
        previousSurface = null
        surface?.let { fingerprints.remove(it) }
    }

    private fun resetFor(date: String) {
        if (daily.date == date) return
        daily = GuardDaily(date = date)
        previousSurface = null
        fingerprints.clear()
        lastCountAt.clear()
    }

    companion object {
        const val MIN_INTERVAL_MILLIS = 1_500L
    }
}
