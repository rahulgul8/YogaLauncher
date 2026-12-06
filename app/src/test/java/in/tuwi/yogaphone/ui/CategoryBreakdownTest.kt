package `in`.tuwi.yogaphone.ui

import `in`.tuwi.yogaphone.data.db.UsageAggregateEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryBreakdownTest {
    @Test
    fun `groups categories and sorts apps and categories by minutes`() {
        val rows = listOf(
            UsageAggregateEntity("2026-11-08", "maps", 12, false),
            UsageAggregateEntity("2026-11-08", "video", 40, true),
            UsageAggregateEntity("2026-11-07", "video", 5, true),
            UsageAggregateEntity("2026-11-08", "music", 25, false),
            UsageAggregateEntity("2026-11-08", "uncategorized", 3, false),
        )

        val result = categoryBreakdown(
            rows,
            mapOf("maps" to "tools", "video" to "media", "music" to "media"),
            mapOf("tools" to "Tools", "media" to "Media"),
        )

        assertEquals(listOf("Media", "Tools", "Other"), result.map { it.name })
        assertEquals(70, result[0].minutes)
        assertEquals(listOf("video" to 45L, "music" to 25L), result[0].apps)
        assertEquals(listOf("uncategorized" to 3L), result[2].apps)
    }
}
