package `in`.tuwi.yogaphone.weather

import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs

/** A predicted urge-storm hour with its expected strength. */
data class Storm(val hour: Int, val expected: Double)

/**
 * Daily urge forecast for [date].
 *
 * [learning] is true while there is not enough history to trust the prediction.
 */
data class Forecast(
    val date: LocalDate,
    val daysOfData: Int,
    val storms: List<Storm>,
    val hourly: List<Double>
) {
    val learning: Boolean get() = daysOfData < UrgeForecast.MIN_DAYS
}

object UrgeForecast {
    const val MIN_DAYS = 5
    const val STORM_THRESHOLD = 1.0

    /** History window length in days (inclusive of date.minusDays(28)). */
    private const val WINDOW_DAYS = 28L

    /** Weight applied to days that share the weekday of the forecast date. */
    private const val SAME_WEEKDAY_WEIGHT = 2.0

    private const val MAX_STORMS = 2

    /** Uses history days strictly before [date] and not older than date.minusDays(28). daysOfData = number of such days.
     *  hourly[h] (24 values) = weighted mean of counts at hour h over those days; weight 2.0 when the day has the same DayOfWeek as [date], else 1.0. No days: all 0.0.
     *  storms: walk hours ordered by hourly value descending (ties: earlier hour first); pick an hour if its value >= STORM_THRESHOLD and it is not within 1 hour (|h1-h2| <= 1) of an hour already picked; stop at 2 picks. Return picks sorted by hour. When learning is true, storms is still computed. */
    fun forecast(history: Map<LocalDate, IntArray>, date: LocalDate): Forecast {
        val oldest = date.minusDays(WINDOW_DAYS)
        val days = history.keys.filter { it < date && !it.isBefore(oldest) }.sorted()

        val weighted = DoubleArray(24)
        var totalWeight = 0.0
        for (day in days) {
            val counts = history[day] ?: continue
            val weight = if (day.dayOfWeek == date.dayOfWeek) SAME_WEEKDAY_WEIGHT else 1.0
            totalWeight += weight
            for (hour in 0 until 24) {
                val count = counts.getOrElse(hour) { 0 }
                weighted[hour] += count * weight
            }
        }
        if (totalWeight > 0.0) {
            for (hour in 0 until 24) weighted[hour] /= totalWeight
        }
        val hourly = weighted.toList()

        // Hours ordered by value descending; ties keep the earlier hour first.
        val order = (0 until 24).sortedWith(Comparator { a, b ->
            val byValue = weighted[b].compareTo(weighted[a])
            if (byValue != 0) byValue else a.compareTo(b)
        })
        val picked = ArrayList<Storm>(MAX_STORMS)
        for (hour in order) {
            if (picked.size >= MAX_STORMS) break
            val value = weighted[hour]
            if (value < STORM_THRESHOLD) continue
            if (picked.any { abs(it.hour - hour) <= 1 }) continue
            picked.add(Storm(hour, value))
        }
        val storms = picked.sortedBy { it.hour }

        return Forecast(date, days.size, storms, hourly)
    }

    /** 0 -> "12 am", 9 -> "9 am", 12 -> "12 pm", 16 -> "4 pm", 23 -> "11 pm". */
    fun label(hour: Int): String {
        val h12 = hour % 12
        val shown = if (h12 == 0) 12 else h12
        val suffix = if (hour < 12) "am" else "pm"
        return "$shown $suffix"
    }

    /** The storm whose hour equals now.hour or now.hour + 1 (the hour before a storm counts), else null. If two match, the earlier hour. */
    fun stormNow(storms: List<Storm>, now: LocalTime): Storm? {
        val current = now.hour
        var match: Storm? = null
        for (storm in storms) {
            if (storm.hour == current || storm.hour == current + 1) {
                if (match == null || storm.hour < match.hour) match = storm
            }
        }
        return match
    }
}
