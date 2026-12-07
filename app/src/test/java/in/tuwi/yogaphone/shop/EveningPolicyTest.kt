package `in`.tuwi.yogaphone.shop

import java.time.LocalTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EveningPolicyTest {
    private val day = "2026-12-07"

    @Test fun showsAfterSevenWhenSomethingHappened() {
        assertTrue(EveningPolicy.shouldShow(LocalTime.of(19, 0), day, day, 3, 0, null))
        assertTrue(EveningPolicy.shouldShow(LocalTime.of(23, 59), day, day, 0, 1, "2026-12-06"))
    }

    @Test fun hiddenBeforeSeven() = assertFalse(EveningPolicy.shouldShow(LocalTime.of(18, 59), day, day, 3, 2, null))

    @Test fun hiddenOnceClosedToday() = assertFalse(EveningPolicy.shouldShow(LocalTime.of(21, 0), day, day, 3, 2, day))

    @Test fun hiddenOnQuietDays() {
        assertFalse(EveningPolicy.shouldShow(LocalTime.of(21, 0), day, day, 0, 0, null))
        assertFalse(EveningPolicy.shouldShow(LocalTime.of(21, 0), day, "2026-12-06", 5, 0, null))
    }
}
