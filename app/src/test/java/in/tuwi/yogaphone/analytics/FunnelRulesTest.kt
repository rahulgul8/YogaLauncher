package `in`.tuwi.yogaphone.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class FunnelRulesTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun at(day: Int, hour: Int) = LocalDateTime.of(2026, 12, day, hour, 0).atZone(zone).toInstant().toEpochMilli()

    @Test fun dayIndexCountsLocalCalendarDays() {
        assertEquals(0, FunnelRules.dayIndex(at(7, 23), at(7, 23), zone))
        assertEquals(1, FunnelRules.dayIndex(at(7, 23), at(8, 0), zone))
        assertEquals(7, FunnelRules.dayIndex(at(1, 9), at(8, 9), zone))
    }

    @Test fun dayIndexNeverNegative() = assertEquals(0, FunnelRules.dayIndex(at(8, 9), at(7, 9), zone))

    @Test fun activeStepsWindows() {
        assertEquals(emptyList<FunnelStep>(), FunnelRules.activeSteps(0))
        assertEquals(listOf(FunnelStep.ACTIVE_DAY_1), FunnelRules.activeSteps(1))
        assertEquals(emptyList<FunnelStep>(), FunnelRules.activeSteps(2))
        assertEquals(listOf(FunnelStep.ACTIVE_WEEK_1), FunnelRules.activeSteps(7))
        assertEquals(listOf(FunnelStep.ACTIVE_WEEK_1), FunnelRules.activeSteps(13))
        assertEquals(emptyList<FunnelStep>(), FunnelRules.activeSteps(14))
        assertEquals(listOf(FunnelStep.ACTIVE_WEEK_4), FunnelRules.activeSteps(28))
        assertEquals(emptyList<FunnelStep>(), FunnelRules.activeSteps(35))
    }

    @Test fun markRecordsOnceWithFirstDay() {
        val first = FunnelRules.mark(FunnelRecord(), FunnelStep.GUARD_ON, 2)!!
        assertEquals(2, first.reached[FunnelStep.GUARD_ON])
        assertTrue(FunnelStep.GUARD_ON in first.unsent)
        assertNull(FunnelRules.mark(first, FunnelStep.GUARD_ON, 5))
    }

    @Test fun acknowledgeClearsOnlySent() {
        val r = FunnelRules.mark(FunnelRules.mark(FunnelRecord(), FunnelStep.OPENED, 0)!!, FunnelStep.GUARD_ON, 0)!!
        val after = FunnelRules.acknowledge(r, setOf(FunnelStep.OPENED))
        assertEquals(setOf(FunnelStep.GUARD_ON), after.unsent)
        assertEquals(r.reached, after.reached)
    }

    @Test fun encodeDecodeRoundTrip() {
        val r = FunnelRules.acknowledge(
            FunnelRules.mark(FunnelRules.mark(FunnelRecord(), FunnelStep.OPENED, 0)!!, FunnelStep.PURCHASED_YEARLY, 12)!!,
            setOf(FunnelStep.OPENED))
        assertEquals(r, FunnelRules.decode(FunnelRules.encode(r)))
    }

    @Test fun decodeDropsUnknownAndBroken() {
        val r = FunnelRules.decode("OPENED:0,FUTURE_STEP:3*,GUARD_ON:x,FIRST_BLOCK:4*")
        assertEquals(mapOf(FunnelStep.OPENED to 0, FunnelStep.FIRST_BLOCK to 4), r.reached)
        assertEquals(setOf(FunnelStep.FIRST_BLOCK), r.unsent)
        assertEquals(FunnelRecord(), FunnelRules.decode(null))
    }
}
