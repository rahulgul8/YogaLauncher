package `in`.tuwi.yogaphone.shop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedPlanTest {
    @Test fun examples() {
        assertEquals(listOf(5, 5, 5), FeedPlan.dwells(15))
        assertEquals(List(6) { 5 }, FeedPlan.dwells(30))
        assertEquals(listOf(8, 8, 8, 8, 7, 7, 7, 7), FeedPlan.dwells(60))
        assertEquals(List(8) { 15 }, FeedPlan.dwells(120))
        assertEquals(listOf(5, 4, 4, 4), FeedPlan.dwells(17))
        assertEquals(listOf(1, 1, 0), FeedPlan.dwells(2))
        assertEquals(listOf(0, 0, 0), FeedPlan.dwells(0))
        assertEquals(listOf(0, 0, 0), FeedPlan.dwells(-4))
    }

    @Test fun alwaysSumsToTheWait() {
        for (wait in 0..240) {
            val d = FeedPlan.dwells(wait)
            assertEquals(wait, d.sum())
            assertTrue(d.size in 3..8)
        }
    }
}
