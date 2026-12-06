package `in`.tuwi.yogaphone.focus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PausePassBudgetTest {
    private val min = 60_000L
    private val now = 1_000_000_000L
    private val endOfDay = now + 10 * 60 * min

    @Test fun usageAcrossTwoSessionsLeavesTheRest() {
        var pass = PausePassBudget.grant(15, now, counted = true, endOfDay = endOfDay)
        pass = pass.withUsage(5 * min)
        // Away for 40 minutes: the clock does not burn a counted pass.
        val later = now + 40 * min
        assertTrue(pass.isActive(later) || later >= pass.expiresAt)
        assertEquals(10 * min, pass.remainingMs(now + 6 * min))
        pass = pass.withUsage(10 * min)
        assertFalse(pass.isActive(now + 20 * min))
        assertEquals(0, pass.remainingMs(now + 20 * min))
    }

    @Test fun usageClampsToBudget() {
        val pass = PausePassBudget.grant(5, now, true, endOfDay).withUsage(99 * min)
        assertEquals(5 * min, pass.usedMs)
        assertEquals(0, pass.remainingMs(now))
    }

    @Test fun capIsThreeTimesBudgetWithAnHourFloor() {
        assertEquals(now + 60 * min, PausePassBudget.grant(5, now, true, endOfDay).expiresAt)
        assertEquals(now + 60 * min, PausePassBudget.grant(20, now, true, endOfDay).expiresAt)
        assertEquals(now + 90 * min, PausePassBudget.grant(30, now, true, endOfDay).expiresAt)
    }

    @Test fun capEndsAtMidnightButNeverBeforeTheBudget() {
        assertEquals(now + 30 * min, PausePassBudget.grant(15, now, true, now + 30 * min).expiresAt)
        assertEquals(now + 15 * min, PausePassBudget.grant(15, now, true, now + 5 * min).expiresAt)
    }

    @Test fun capStopsAFarAwayReopen() {
        val pass = PausePassBudget.grant(15, now, true, endOfDay)
        assertTrue(pass.isActive(now + 59 * min))
        assertFalse(pass.isActive(now + 60 * min))
    }

    @Test fun clockPassIsAWallClock() {
        val pass = PausePassBudget.grant(15, now, counted = false, endOfDay = endOfDay).withUsage(10 * min)
        assertEquals(0, pass.usedMs)
        assertTrue(pass.isActive(now + 15 * min - 1))
        assertFalse(pass.isActive(now + 15 * min))
    }

    @Test fun roundTripAndOldFormat() {
        val counted = PausePassBudget.grant(10, now, true, endOfDay).withUsage(3 * min)
        val raw = PausePassBudget.encode(mapOf("a.b" to counted)) + "old.app|${now + 5 * min}" + "junk" + "x|1|2"
        val decoded = PausePassBudget.decode(raw)
        assertEquals(counted, decoded["a.b"])
        assertEquals(PausePass(0, 0, now + 5 * min, false), decoded["old.app"])
        assertNull(decoded["junk"]); assertNull(decoded["x"])
        assertEquals(setOf("a.b", "old.app"), PausePassBudget.active(decoded, now).keys)
    }

    @Test fun usageDeltaIgnoresJumpsAndFirstTick() {
        assertEquals(0, PausePassBudget.usageDelta(null, now))
        assertEquals(1_000, PausePassBudget.usageDelta(now, now + 1_000))
        assertEquals(0, PausePassBudget.usageDelta(now, now - 5))
        assertEquals(0, PausePassBudget.usageDelta(now, now + PausePassBudget.MAX_TICK_GAP_MS + 1))
    }

    @Test fun timerText() {
        assertEquals("8 min left", PassTimerFormat.text(7 * min + 1))
        assertEquals("1 min left", PassTimerFormat.text(60_000))
        assertEquals("45 s left", PassTimerFormat.text(45_000))
        assertEquals("0:09", PassTimerFormat.text(9_000))
        assertEquals("0:01", PassTimerFormat.text(1))
        assertEquals("0:00", PassTimerFormat.text(0))
    }

    @Test fun timerPhases() {
        assertEquals(0f, PassTimerFormat.warmth(10 * min, 15 * min), 0.001f)
        assertEquals(1f, PassTimerFormat.warmth(0, 15 * min), 0.001f)
        assertTrue(PassTimerFormat.warmth(2 * min, 15 * min) in 0.01f..0.99f)
        assertTrue(PassTimerFormat.pulsing(2 * min))
        assertFalse(PassTimerFormat.pulsing(2 * min + 1))
        assertFalse(PassTimerFormat.pulsing(0))
        assertEquals(0.5f, PassTimerFormat.progress(5 * min, 10 * min), 0.001f)
    }
}
