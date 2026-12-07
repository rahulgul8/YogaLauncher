package `in`.tuwi.yogaphone.weather

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class UrgeRowsTest {
    private val today = LocalDate.of(2026, 12, 28)

    /** "YYYY-MM-DD|c0,c1,...,c23" */
    private fun row(day: LocalDate, counts: IntArray): String =
        day.toString() + "|" + counts.joinToString(",")

    private fun counts(vararg values: Int): IntArray {
        val out = IntArray(24)
        values.forEachIndexed { index, value -> out[index] = value }
        return out
    }

    @Test fun addsToANewDate() {
        val rows = UrgeRows.add(emptySet(), today, 9, today)
        assertEquals(1, rows.size)
        val parsed = UrgeRows.parse(rows)
        assertEquals(setOf(today), parsed.keys)
        assertEquals(1, parsed.getValue(today)[9])
        assertEquals(0, parsed.getValue(today)[8])
    }

    @Test fun addsTwiceToTheSameHour() {
        val first = UrgeRows.add(emptySet(), today, 14, today)
        val second = UrgeRows.add(first, today, 14, today)
        val parsed = UrgeRows.parse(second)
        assertEquals(2, parsed.getValue(today)[14])
        assertEquals(24, parsed.getValue(today).size)
    }

    @Test fun invalidHourLeavesCountsUnchanged() {
        val existing = row(today, counts(3))
        for (bad in listOf(24, -1)) {
            val rows = UrgeRows.add(setOf(existing), today, bad, today)
            val parsed = UrgeRows.parse(rows)
            assertEquals(3, parsed.getValue(today)[0])
            assertTrue(parsed.getValue(today).sum() == 3)
        }
        // A bad hour never records a count, even when the day has no row yet.
        val fresh = UrgeRows.parse(UrgeRows.add(emptySet(), today, 24, today))
        assertTrue(fresh.values.all { it.sum() == 0 })
    }

    @Test fun dropsRowsOlderThanKeepDays() {
        val kept = LocalDate.of(2026, 12, 1)
        val dropped = LocalDate.of(2026, 11, 30)
        val rows = UrgeRows.add(
            setOf(row(kept, counts(1)), row(dropped, counts(1))),
            today, 9, today
        )
        assertTrue(rows.any { it.startsWith("2026-12-01|") })
        assertFalse(rows.any { it.startsWith("2026-11-30|") })
        assertNull(UrgeRows.parse(rows)[dropped])
    }

    @Test fun dropsFutureRows() {
        val future = today.plusDays(1)
        val rows = UrgeRows.add(setOf(row(future, counts(2))), today, 9, today)
        assertFalse(rows.any { it.startsWith(future.toString()) })
        assertNull(UrgeRows.parse(rows)[future])
        assertEquals(1, UrgeRows.parse(rows).size)
    }

    @Test fun malformedRowsAreIgnoredByParseAndRemovedByAdd() {
        val good = row(today, counts(1))
        val malformed = setOf(
            "not-a-row",
            "2026-13-40|" + counts(1).joinToString(","),
            row(today.minusDays(1), IntArray(23)),
            row(today.minusDays(2), counts(-1)),
        )
        val parsed = UrgeRows.parse(malformed + good)
        assertEquals(setOf(today), parsed.keys)
        val rows = UrgeRows.add(malformed + good, today, 9, today)
        assertEquals(1, rows.size)
        assertTrue(rows.all { it.startsWith(today.toString()) })
    }

    @Test fun parseReturnsTwentyFourLengthArrays() {
        val parsed = UrgeRows.parse(setOf(row(today, counts(5, 7))))
        assertEquals(1, parsed.size)
        val hours = parsed.getValue(today)
        assertEquals(24, hours.size)
        assertArrayEquals(counts(5, 7), hours)
    }
}
