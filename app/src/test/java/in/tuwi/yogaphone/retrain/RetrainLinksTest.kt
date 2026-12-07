package `in`.tuwi.yogaphone.retrain

import `in`.tuwi.yogaphone.guard.GuardSurface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RetrainLinksTest {
    @Test fun youtubeSearchesShorts() = assertEquals(
        RetrainLink("https://www.youtube.com/results?search_query=guitar+shorts", "com.google.android.youtube"),
        RetrainLinks.forSurface(GuardSurface.YOUTUBE, "guitar"))

    @Test fun instagramOpensAHashtag() = assertEquals(
        "https://www.instagram.com/explore/tags/streetfood/", RetrainLinks.forSurface(GuardSurface.INSTAGRAM, " Street Food ")?.url)

    @Test fun nothingWithoutATopicOrForStatus() {
        assertNull(RetrainLinks.forSurface(GuardSurface.YOUTUBE, "  "))
        assertNull(RetrainLinks.forSurface(GuardSurface.INSTAGRAM, "!!!"))
        assertNull(RetrainLinks.forSurface(GuardSurface.WHATSAPP_STATUS, "guitar"))
    }
}
