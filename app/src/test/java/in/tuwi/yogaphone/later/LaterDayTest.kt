package `in`.tuwi.yogaphone.later

import `in`.tuwi.yogaphone.guard.GuardSurface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LaterDayTest {
    private val today = "2026-12-07"
    private val yesterday = "2026-12-06"

    @Test fun addOnNewDayStartsFresh() {
        val day = LaterRules.add(null, today, 1000L, GuardSurface.YOUTUBE)
        assertEquals(today, day.date)
        assertEquals(1, day.count)
        assertEquals(listOf(1000L), day.tickets)
        assertEquals(1, day.surfaces["YOUTUBE"])
    }

    @Test fun addOnAnotherDateStartsFresh() {
        val old = LaterDay(yesterday, listOf(1L, 2L), mapOf("YOUTUBE" to 2), 1)
        val day = LaterRules.add(old, today, 3000L, GuardSurface.INSTAGRAM)
        assertEquals(today, day.date)
        assertEquals(listOf(3000L), day.tickets)
        assertEquals(mapOf("INSTAGRAM" to 1), day.surfaces)
        assertEquals(0, day.cameBack)
    }

    @Test fun addOnSameDayKeepsTickets() {
        val first = LaterRules.add(null, today, 1000L, GuardSurface.YOUTUBE)
        val second = LaterRules.add(first, today, 2000L, GuardSurface.YOUTUBE)
        assertEquals(today, second.date)
        assertEquals(2, second.count)
        assertEquals(listOf(1000L, 2000L), second.tickets)
        assertEquals(2, second.surfaces["YOUTUBE"])
    }

    @Test fun cameBackIsCappedAtCount() {
        val day = LaterRules.add(LaterRules.add(null, today, 1L, GuardSurface.YOUTUBE), today, 2L, GuardSurface.YOUTUBE)
        val once = LaterRules.cameBack(day, today)
        assertEquals(1, once.cameBack)
        val twice = LaterRules.cameBack(once, today)
        assertEquals(2, twice.cameBack)
        val third = LaterRules.cameBack(twice, today)
        assertEquals(2, third.cameBack)
        assertEquals(0, third.stayedAway)
    }

    @Test fun cameBackOnAnotherDateResets() {
        val day = LaterDay(yesterday, listOf(1L, 2L), mapOf("YOUTUBE" to 2), 0)
        val reset = LaterRules.cameBack(day, today)
        assertEquals(today, reset.date)
        assertEquals(0, reset.count)
        assertEquals(0, reset.cameBack)
        assertTrue(reset.tickets.isEmpty())
    }

    @Test fun cameBackWithoutTicketsStaysZero() {
        val day = LaterRules.cameBack(LaterDay(today), today)
        assertEquals(0, day.cameBack)
    }

    @Test fun encodeDecodeRoundTrip() {
        val day = LaterRules.add(
            LaterRules.add(null, today, 1765000000000L, GuardSurface.YOUTUBE),
            today, 1765000300000L, GuardSurface.INSTAGRAM,
        ).copy(cameBack = 1)
        val decoded = LaterRules.decode(LaterRules.encode(day))
        assertEquals(day, decoded)
    }

    @Test fun decodeOfBlankOrGarbageReturnsNull() {
        assertNull(LaterRules.decode(""))
        assertNull(LaterRules.decode(null))
        assertNull(LaterRules.decode("garbage"))
    }

    @Test fun stayedAwayCountsTicketsMinusComebacks() {
        val day = LaterRules.add(
            LaterRules.add(null, today, 1L, GuardSurface.YOUTUBE),
            today, 2L, GuardSurface.YOUTUBE,
        )
        assertEquals(2, day.stayedAway)
        assertEquals(1, LaterRules.cameBack(day, today).stayedAway)
    }
}
