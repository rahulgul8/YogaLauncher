package `in`.tuwi.yogaphone.focus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class BreakPolicyTest {
    private val hour = 60 * 60_000L
    private val monday = 1_798_416_000_000L // 2026-12-28T00:00:00Z, a Monday
    private val zone = ZoneId.of("UTC")

    private fun value(
        id: Long = 0,
        created: Long = monday,
        start: Long = created + 2 * hour,
        end: Long = start + hour,
        apps: Set<String>? = null,
    ) = BreakWindow(id, start, end, apps, false, created)

    @Test fun twoHourLeadIsInclusive() {
        assertTrue(BreakPolicy.validate(value(), emptyList(), false, zone).allowed)
        val early = value(start = monday + 2 * hour - 1, end = monday + 3 * hour)
        assertTrue(BreakViolation.LEAD_TIME in BreakPolicy.validate(early, emptyList(), false, zone).violations)
    }

    @Test fun fourHourMaximumIsInclusive() {
        assertTrue(BreakPolicy.validate(value(end = monday + 6 * hour), emptyList(), false, zone).allowed)
        val long = value(end = monday + 6 * hour + 1)
        assertTrue(BreakViolation.DURATION in BreakPolicy.validate(long, emptyList(), false, zone).violations)
    }

    @Test fun freeQuotaIsTwoPerMondayBasedWeek() {
        val first = value(id = 1, start = monday + 3 * hour, end = monday + 4 * hour)
        val second = value(id = 2, start = monday + 24 * hour, end = monday + 25 * hour)
        val third = value(start = monday + 48 * hour, end = monday + 49 * hour)
        assertFalse(BreakPolicy.validate(third, listOf(first), false, zone).violations.contains(BreakViolation.WEEKLY_QUOTA))
        assertTrue(BreakPolicy.validate(third, listOf(first, second), false, zone).violations.contains(BreakViolation.WEEKLY_QUOTA))
    }

    @Test fun proHasNoWeeklyQuota() {
        val existing = (1L..5L).map { day -> value(id = day, start = monday + day * 24 * hour, end = monday + day * 24 * hour + hour) }
        val candidate = value(start = monday + 6 * 24 * hour, end = monday + 6 * 24 * hour + hour)
        assertTrue(BreakPolicy.validate(candidate, existing, true, zone).allowed)
    }

    @Test fun breaksCannotOverlapButMayTouch() {
        val existing = value(id = 1, start = monday + 3 * hour, end = monday + 5 * hour)
        assertTrue(BreakViolation.OVERLAP in BreakPolicy.validate(
            value(start = monday + 4 * hour, end = monday + 6 * hour), listOf(existing), true, zone).violations)
        assertFalse(BreakViolation.OVERLAP in BreakPolicy.validate(
            value(start = monday + 5 * hour, end = monday + 6 * hour), listOf(existing), true, zone).violations)
    }

    @Test fun shorterIsFreeWhileLongerAndMoreAppsNeedResistance() {
        val old = value(id = 1, end = monday + 5 * hour, apps = setOf("a"))
        assertEquals(BreakChange.FREE, BreakPolicy.change(old, old.copy(endMillis = old.endMillis - 1)))
        assertEquals(BreakChange.FREE, BreakPolicy.change(old, old.copy(apps = emptySet())))
        assertEquals(BreakChange.NEEDS_RESISTANCE, BreakPolicy.change(old, old.copy(endMillis = old.endMillis + 1)))
        assertEquals(BreakChange.NEEDS_RESISTANCE, BreakPolicy.change(old, old.copy(apps = setOf("a", "b"))))
        assertEquals(BreakChange.NEEDS_RESISTANCE, BreakPolicy.change(old, old.copy(apps = null)))
        assertEquals(BreakChange.NEEDS_RESISTANCE, BreakPolicy.change(old, old.copy(includeShorts = true)))
    }
}
