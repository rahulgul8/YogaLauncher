package `in`.tuwi.yogaphone.usage

import `in`.tuwi.yogaphone.usage.ForegroundEvent.Type.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UsageMomentsTest {
    private val min = 60_000L
    private val start = 1_000_000_000L
    private val end = start + 24 * 60 * min
    private fun e(pkg: String, at: Long, type: ForegroundEvent.Type, cls: String? = null) = ForegroundEvent(pkg, start + at * min, type, cls)
    private val excluded = setOf("home")

    @Test fun `opens count arrivals, not activity changes inside an app`() {
        val m = UsageMoments.from(listOf(
            e("", 0, UNLOCKED), e("insta", 1, RESUMED, "Feed"), e("insta", 3, RESUMED, "Story"),
            e("home", 5, RESUMED), e("insta", 6, RESUMED), e("", 8, SCREEN_OFF),
            e("", 20, UNLOCKED), e("insta", 21, RESUMED),
        ), start, end, excluded, now = start + 30 * min)
        assertEquals(3, m.opens["insta"])
        assertNull(m.opens["home"])
        assertEquals(2, m.pickups)
        assertEquals(start, m.firstPickupAt)
    }

    @Test fun `the longest stretch ends at home, screen off or another app`() {
        val m = UsageMoments.from(listOf(
            e("yt", 10, RESUMED), e("home", 25, RESUMED),
            e("insta", 30, RESUMED), e("insta", 40, RESUMED, "Reels"), e("", 77, LOCKED),
            e("maps", 80, RESUMED), e("chat", 85, RESUMED),
        ), start, end, excluded, now = start + 90 * min)
        assertEquals(UsageMoments.Stretch("insta", start + 30 * min, 47 * min), m.longest)
    }

    @Test fun `a stretch still running is cut at now, and one from before midnight at the start`() {
        val m = UsageMoments.from(listOf(e("netflix", -30, RESUMED)), start, end, excluded, now = start + 50 * min)
        assertEquals(UsageMoments.Stretch("netflix", start, 50 * min), m.longest)
        assertNull(m.opens["netflix"])
    }

    @Test fun `minutes between pickups`() {
        val m = UsageMoments(emptyMap(), null, start, 4)
        assertEquals(15L, m.minutesBetweenPickups(start + 60 * min))
        assertNull(m.copy(pickups = 1).minutesBetweenPickups(start + 60 * min))
    }

    @Test fun `hardest window is the busiest three hours`() {
        val hours = MutableList(24) { 0L }.apply { this[9] = 10; this[21] = 20; this[22] = 25; this[23] = 15 }
        assertEquals(21 to 85, UsageMoments.hardestWindow(hours))
        assertNull(UsageMoments.hardestWindow(List(24) { 0L }))
    }
}
