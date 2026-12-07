package `in`.tuwi.yogaphone.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class UrgeForecastTest {

    private fun day(vararg counts: Pair<Int, Int>): IntArray {
        val arr = IntArray(24)
        for ((hour, value) in counts) arr[hour] = value
        return arr
    }

    @Test fun emptyHistoryHasNoStormsAndIsLearning() {
        val date = LocalDate.of(2024, 1, 10)
        val forecast = UrgeForecast.forecast(emptyMap(), date)

        assertEquals(24, forecast.hourly.size)
        assertTrue(forecast.hourly.all { it == 0.0 })
        assertEquals(0, forecast.daysOfData)
        assertTrue(forecast.storms.isEmpty())
        assertTrue(forecast.learning)
    }

    @Test fun sevenDaysProduceTwoStorms() {
        val date = LocalDate.of(2024, 1, 10)
        val history = (1..7).associate { offset ->
            date.minusDays(offset.toLong()) to day(16 to 3, 23 to 2, 17 to 1)
        }

        val forecast = UrgeForecast.forecast(history, date)

        assertEquals(7, forecast.daysOfData)
        assertTrue(!forecast.learning)
        // Hour 16 leads (3.0), hour 23 is second (2.0) and hour 17 (1.0) is adjacent
        // to hour 16, so at most two storms are reported.
        assertEquals(listOf(16, 23), forecast.storms.map { it.hour })
        assertEquals(3.0, forecast.hourly[16], 1e-9)
        assertEquals(1.0, forecast.hourly[17], 1e-9)
        assertEquals(2.0, forecast.hourly[23], 1e-9)
    }

    @Test fun sameWeekdayDaysGetDoubleWeight() {
        val date = LocalDate.of(2024, 1, 10) // Wednesday
        val history = mapOf(
            date.minusDays(1) to day(5 to 4),  // Tuesday, weight 1
            date.minusDays(7) to day(5 to 1)   // Wednesday, weight 2
        )

        val forecast = UrgeForecast.forecast(history, date)

        assertEquals(2, forecast.daysOfData)
        // (4 * 1 + 1 * 2) / (1 + 2) = 2.0, not the unweighted 2.5.
        assertEquals(2.0, forecast.hourly[5], 1e-9)
    }

    @Test fun daysOnOrAfterDateAreIgnored() {
        val date = LocalDate.of(2024, 1, 10)
        val history = mapOf(
            date.minusDays(1) to day(5 to 2),
            date to day(5 to 9),
            date.plusDays(1) to day(5 to 9)
        )

        val forecast = UrgeForecast.forecast(history, date)

        assertEquals(1, forecast.daysOfData)
        assertEquals(2.0, forecast.hourly[5], 1e-9)
    }

    @Test fun daysOlderThan28DaysAreIgnored() {
        val date = LocalDate.of(2024, 1, 10)
        val history = mapOf(
            date.minusDays(28) to day(5 to 2), // inclusive lower bound
            date.minusDays(29) to day(5 to 9)
        )

        val forecast = UrgeForecast.forecast(history, date)

        assertEquals(1, forecast.daysOfData)
        assertEquals(2.0, forecast.hourly[5], 1e-9)
    }

    @Test fun labelsUseTwelveHourClock() {
        assertEquals("12 am", UrgeForecast.label(0))
        assertEquals("9 am", UrgeForecast.label(9))
        assertEquals("12 pm", UrgeForecast.label(12))
        assertEquals("4 pm", UrgeForecast.label(16))
        assertEquals("11 pm", UrgeForecast.label(23))
    }

    @Test fun stormNowMatchesCurrentAndNextHour() {
        val storms = listOf(Storm(16, 2.0))

        assertEquals(16, UrgeForecast.stormNow(storms, LocalTime.of(15, 30))?.hour)
        assertEquals(16, UrgeForecast.stormNow(storms, LocalTime.of(16, 10))?.hour)
        assertNull(UrgeForecast.stormNow(storms, LocalTime.of(17, 0)))
    }

    @Test fun stormNowPrefersTheEarlierHourWhenTwoMatch() {
        val storms = listOf(Storm(16, 1.5), Storm(17, 3.0))

        assertEquals(16, UrgeForecast.stormNow(storms, LocalTime.of(16, 0))?.hour)
    }
}
