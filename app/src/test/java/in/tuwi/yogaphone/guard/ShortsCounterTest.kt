package `in`.tuwi.yogaphone.guard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortsCounterTest {
    private fun counter() = ShortsCounter(hourAt = { (it / 3_600_000L).toInt() % 24 })

    @Test fun aNewFingerprintCountsAndTheSameFingerprintDoesNot() {
        val counter = counter()
        assertTrue(counter.evaluate(GuardSurface.YOUTUBE, "first", 0, "2026-11-22"))
        assertFalse(counter.evaluate(GuardSurface.YOUTUBE, "first", 2_000, "2026-11-22"))
        assertTrue(counter.evaluate(GuardSurface.YOUTUBE, "second", 2_001, "2026-11-22"))
        assertEquals(2, counter.daily.watched[GuardSurface.YOUTUBE])
    }

    @Test fun changesWithinOneAndAHalfSecondsDoNotCount() {
        val counter = counter()
        counter.evaluate(GuardSurface.YOUTUBE, "first", 0, "2026-11-22")
        assertFalse(counter.evaluate(GuardSurface.YOUTUBE, "second", 1_499, "2026-11-22"))
        assertEquals(1, counter.daily.watched.values.sum())
    }

    @Test fun totalContinuesAcrossSurfacesAndTracksTheHour() {
        val counter = counter()
        counter.evaluate(GuardSurface.YOUTUBE, "youtube", 3_600_000, "2026-11-22")
        counter.evaluate(GuardSurface.INSTAGRAM, "instagram", 3_600_100, "2026-11-22")
        counter.evaluate(GuardSurface.BROWSER_YOUTUBE, "browser", 7_200_000, "2026-11-22")
        assertEquals(3, counter.daily.watched.values.sum())
        assertEquals(2, counter.daily.watchedByHour[1])
        assertEquals(1, counter.daily.watchedByHour[2])
    }

    @Test fun aNewDateResetsCounts() {
        val counter = counter()
        counter.evaluate(GuardSurface.YOUTUBE, "first", 0, "2026-11-22")
        counter.evaluate(GuardSurface.INSTAGRAM, "second", 86_400_000, "2026-11-23")
        assertEquals("2026-11-23", counter.daily.date)
        assertEquals(1, counter.daily.watched.values.sum())
        assertEquals(0, counter.daily.watched[GuardSurface.YOUTUBE] ?: 0)
    }

    @Test fun blockedTicksDoNotCount() {
        val counter = counter()
        counter.blocked(GuardSurface.YOUTUBE, "2026-11-22")
        counter.blocked(GuardSurface.YOUTUBE, "2026-11-22")
        assertEquals(0, counter.daily.watched.values.sum())
        assertTrue(counter.daily.watchedByHour.isEmpty())
    }
}
