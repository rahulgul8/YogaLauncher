package `in`.tuwi.yogaphone.guard

import org.junit.Assert.*
import org.junit.Test

class ShortsDetectorTest {
    private class Node(override val viewId: String? = null, override val text: CharSequence? = null,
        override val className: String? = null,
        val children: List<Node> = emptyList(),
        override val contentDescription: CharSequence? = null) : NodeView {
        override val childCount get() = children.size
        var recycled = false
        override fun child(index: Int) = children[index]
        override fun recycle() { recycled = true }
    }
    private val enabled = GuardSurface.entries.toSet()
    @Test fun nativeIdsMatchTheirPackageOnly() {
        ShortsDetector.youtubeIds.forEach { id ->
            assertEquals(GuardSurface.YOUTUBE, ShortsDetector.detect("com.google.android.youtube", Node(children = listOf(Node("com.google.android.youtube:id/$id"))), enabled))
            assertNull(ShortsDetector.detect("com.instagram.android", Node(id), enabled))
        }
        ShortsDetector.instagramIds.forEach { id ->
            assertEquals(GuardSurface.INSTAGRAM, ShortsDetector.detect("com.instagram.android", Node("com.instagram.android:id/$id"), enabled))
            assertNull(ShortsDetector.detect("com.google.android.youtube", Node(id), enabled))
        }
        assertNull(ShortsDetector.detect("com.google.android.youtube", Node("video_player", "Shorts"), enabled))
        assertNull(ShortsDetector.detect("com.instagram.android", Node("feed", "Reels"), enabled))
        assertNull(ShortsDetector.detect("com.google.android.youtube", Node("shorts_container"), emptySet()))
    }
    @Test fun browsersOnlyMatchAddressBarAndExactHostsAndPaths() {
        ShortsDetector.browserAddressIds.forEach { (pkg, ids) -> ids.forEach { id ->
            assertEquals(GuardSurface.BROWSER_YOUTUBE, ShortsDetector.detect(pkg, Node(id, "https://www.youtube.com/shorts/123"), enabled))
            assertEquals(GuardSurface.BROWSER_INSTAGRAM, ShortsDetector.detect(pkg, Node(id, "instagram.com/reels/123"), enabled))
            listOf("https://youtube.com/watch?v=123", "https://instagram.com/profile", "https://youtube.com.evil.test/shorts/123", "https://evil.test/youtube.com/shorts", "https://youtube.com/shortstuff").forEach { url ->
                assertNull(ShortsDetector.detect(pkg, Node(id, url), enabled))
            }
            assertNull(ShortsDetector.detect(pkg, Node("page_text", "youtube.com/shorts/123"), enabled))
            assertNull(ShortsDetector.detect(pkg, Node(id, "youtube.com/shorts/123"), setOf(GuardSurface.YOUTUBE)))
        } }
    }
    @Test fun walkIsBoundedAndAcquiredNodesAreReleased() {
        val children = List(399) { Node() } + Node("shorts_container")
        val root = Node(children = children)
        assertNull(ShortsDetector.detect("com.google.android.youtube", root, enabled))
        assertTrue(root.recycled)
        assertTrue(children.take(399).all { it.recycled })
        assertFalse(children.last().recycled)
        var deep = Node("shorts_container")
        repeat(31) { deep = Node(children = listOf(deep)) }
        assertNull(ShortsDetector.detect("com.google.android.youtube", deep, enabled))
        val hit = Node("shorts_container")
        val parent = Node(children = listOf(hit))
        assertEquals(GuardSurface.YOUTUBE, ShortsDetector.detect("com.google.android.youtube", parent, enabled))
        assertTrue(parent.recycled && hit.recycled)
    }
    @Test fun statusActivityOnlyMatchesEnabledWhatsAppViewers() {
        ShortsDetector.whatsappPackages.forEach { pkg ->
            assertEquals(GuardSurface.WHATSAPP_STATUS, ShortsDetector.detectByClass(pkg,
                "com.whatsapp.status.playback.StatusPlaybackActivity", enabled))
            listOf<String?>(null, "com.whatsapp.HomeActivity", "com.whatsapp.Conversation",
                "com.whatsapp.camera.CameraActivity", "android.widget.Toast", "android.view.View").forEach { name ->
                assertNull(ShortsDetector.detectByClass(pkg, name, enabled))
            }
            assertNull(ShortsDetector.detectByClass(pkg, "StatusPlaybackActivity", emptySet()))
        }
        assertNull(ShortsDetector.detectByClass("com.instagram.android", "StatusPlaybackActivity", enabled))
    }
    @Test fun statusIdsAreScopedAndDoNotMatchOrdinaryWhatsAppScreens() {
        ShortsDetector.whatsappPackages.forEach { pkg ->
            ShortsDetector.whatsappStatusIds.forEach { id ->
                val node = Node("$pkg:id/$id")
                assertEquals(GuardSurface.WHATSAPP_STATUS, ShortsDetector.detect(pkg, node, enabled))
                assertTrue(node.recycled)
                assertNull(ShortsDetector.detect(pkg, Node("other.package:id/$id"), enabled))
                assertNull(ShortsDetector.detect(pkg, Node(id), emptySet()))
                assertNull(ShortsDetector.detect("com.google.android.youtube", Node(id), enabled))
            }
            listOf("updates_list", "status_list", "conversation", "calls", "camera").forEach { id ->
                assertNull(ShortsDetector.detect(pkg, Node(id, "Status"), enabled))
            }
        }
        assertTrue(ShortsDetector.supportedPackages(setOf(GuardSurface.WHATSAPP_STATUS)).containsAll(ShortsDetector.whatsappPackages))
        assertTrue(ShortsDetector.supportedPackages(emptySet()).intersect(ShortsDetector.whatsappPackages).isEmpty())
    }

    @Test fun fingerprintUsesTextViewsUnderThePagerWithoutReturningTheirText() {
        val author = Node(text = "Author name", className = "android.widget.TextView")
        val caption = Node(text = "A private caption", className = "android.widget.TextView")
        val pager = Node("com.google.android.youtube:id/reel_recycler", children = listOf(author, caption))
        val root = Node(children = listOf(pager))
        val fingerprint = ShortsDetector.fingerprint("com.google.android.youtube", root, GuardSurface.YOUTUBE)
        assertTrue(fingerprint.isNotBlank())
        assertFalse(fingerprint.contains("Author name"))
        assertFalse(fingerprint.contains("private caption"))
        assertTrue(root.recycled && pager.recycled && author.recycled && caption.recycled)
    }

    @Test fun describedViewsStandInWhenThePagerHasNoTextViews() {
        fun print(title: String, likes: String): String {
            val pager = Node("com.google.android.youtube:id/reel_recycler", children = listOf(
                Node(className = "android.widget.Button", contentDescription = likes),
                Node(className = "android.view.View", contentDescription = title)))
            return ShortsDetector.fingerprint("com.google.android.youtube", Node(children = listOf(pager)), GuardSurface.YOUTUBE)
        }
        assertTrue(print("First video", "10 likes").isNotBlank())
        assertEquals(print("First video", "10 likes"), print("First video", "11 likes"))
        assertNotEquals(print("First video", "10 likes"), print("Second video", "10 likes"))
        assertFalse(print("First video", "10 likes").contains("First video"))
    }
}
