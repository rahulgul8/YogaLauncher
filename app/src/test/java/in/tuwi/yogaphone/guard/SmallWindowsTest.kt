package `in`.tuwi.yogaphone.guard

import org.junit.Assert.*
import org.junit.Test

class SmallWindowsTest {
    private class Node(override val viewId: String? = null, val children: List<Node> = emptyList()) : NodeView {
        override val text: CharSequence? = null
        override val className: String? = null
        override val contentDescription: CharSequence? = null
        override val childCount get() = children.size
        override fun child(index: Int) = children[index]
    }
    private val youtube = "com.google.android.youtube"
    private val enabled = setOf(GuardSurface.YOUTUBE)
    private fun window(id: String, pkg: String = youtube) =
        SmallWindow(pkg, Node(children = listOf(Node("$pkg:id/$id")))) {}

    @Test fun aShortInASmallWindowIsFound() {
        val small = window("reel_watch_player")
        val found = SmallWindows.shortVideo(listOf(small), enabled)
        assertEquals(GuardSurface.YOUTUBE, found?.surface)
        assertSame(small, found?.window)
    }

    @Test fun regularVideosOtherAppsAndSwitchedOffSurfacesAreLeftAlone() {
        assertNull(SmallWindows.shortVideo(listOf(window("watch_player")), enabled))
        assertNull(SmallWindows.shortVideo(listOf(window("reel_watch_player", "org.example.maps")), enabled))
        assertNull(SmallWindows.shortVideo(listOf(window("reel_watch_player")), emptySet()))
        assertNull(SmallWindows.shortVideo(emptyList(), enabled))
    }

    @Test fun aPassCoversTheSmallWindowOnlyUntilItEnds() {
        val gate = ShortsGate()
        val settings = mapOf(GuardSurface.YOUTUBE to SurfaceSettings(enabled = true))
        val passes = mapOf(GuardSurface.YOUTUBE to 10_000L)
        val surface = SmallWindows.shortVideo(listOf(window("reel_recycler")), enabled)?.surface
        assertEquals(GateAction.NONE, gate.evaluate(surface, 0, "today", settings, passes, nowEpoch = 9_000))
        assertEquals(GateAction.BACK, gate.evaluate(surface, 2_000, "today", settings, passes, nowEpoch = 11_000))
    }
}
