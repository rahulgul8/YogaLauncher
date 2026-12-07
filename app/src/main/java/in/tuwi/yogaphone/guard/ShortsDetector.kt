package `in`.tuwi.yogaphone.guard

import java.net.URI
import java.util.Locale

/** Children are acquired lazily. detect owns and releases every acquired node, including root. */
interface NodeView {
    val viewId: String?
    val className: String?
    val text: CharSequence?
    val contentDescription: CharSequence?
    val childCount: Int
    fun child(index: Int): NodeView?
    fun recycle() {}
}

object ShortsDetector {
    val youtubeIds = setOf("reel_recycler", "reel_watch_player", "reel_player_page_container", "shorts_container")
    val instagramIds = setOf("clips_viewer_view_pager", "clips_viewer_pager", "clips_video_container", "root_clips_layout")
    val whatsappPackages = setOf("com.whatsapp", "com.whatsapp.w4b")
    // Only Status-specific ids: a generic "playback" id could match a video inside a chat and block WhatsApp itself.
    val whatsappStatusIds = setOf("status_playback_container", "status_playback_page")
    val browserAddressIds = mapOf(
        "com.android.chrome" to setOf("url_bar"),
        "com.sec.android.app.sbrowser" to setOf("location_bar_edit_text", "location_bar_text"),
        "org.mozilla.firefox" to setOf("mozac_browser_toolbar_url_view", "mozac_browser_toolbar_edit_url_view"),
    )
    private val nativeSurfaces = mapOf(
        "com.google.android.youtube" to (GuardSurface.YOUTUBE to youtubeIds),
        "com.instagram.android" to (GuardSurface.INSTAGRAM to instagramIds),
        "com.whatsapp" to (GuardSurface.WHATSAPP_STATUS to whatsappStatusIds),
        "com.whatsapp.w4b" to (GuardSurface.WHATSAPP_STATUS to whatsappStatusIds),
    )

    fun supportedPackages(enabled: Set<GuardSurface>): Set<String> =
        nativeSurfaces.filterValues { it.first in enabled }.keys +
            if (GuardSurface.BROWSER_YOUTUBE in enabled || GuardSurface.BROWSER_INSTAGRAM in enabled)
                browserAddressIds.keys else emptySet()

    fun detectByClass(packageName: String, className: String?, enabled: Set<GuardSurface>): GuardSurface? =
        if (GuardSurface.WHATSAPP_STATUS in enabled && packageName in whatsappPackages &&
            className?.contains("StatusPlayback") == true) GuardSurface.WHATSAPP_STATUS else null

    fun detect(packageName: String, root: NodeView, enabled: Set<GuardSurface>): GuardSurface? {
        var visited = 0
        fun visit(node: NodeView, depth: Int): GuardSurface? {
            try {
                if (visited >= 400 || depth > 30) return null
                visited++
                val id = node.viewId.orEmpty()
                val localId = id.substringAfterLast('/')
                val native = nativeSurfaces[packageName]
                if (native != null && native.first in enabled && localId in native.second &&
                    (id == localId || id.startsWith("$packageName:id/"))) return native.first
                if (localId in browserAddressIds[packageName].orEmpty()) {
                    val surface = browserSurface(node.text?.toString().orEmpty())
                        ?: browserSurface(node.contentDescription?.toString().orEmpty())
                    if (surface in enabled) return surface
                }
                if (depth < 30) for (index in 0 until node.childCount.coerceAtMost(400)) {
                    if (visited >= 400) break
                    val child = node.child(index) ?: continue
                    visit(child, depth + 1)?.let { return it }
                }
                return null
            } finally { node.recycle() }
        }
        return visit(root, 0)
    }

    /**
     * Returns a cheap, non-reversible fingerprint of the first few text nodes under the current pager.
     * YouTube 21.47 has no text views there, only plain views with a description, so those stand in.
     * The source text is released with the accessibility tree and is never returned, stored, or logged.
     */
    fun fingerprint(packageName: String, root: NodeView, surface: GuardSurface): String {
        var visited = 0
        fun collect(container: NodeView): String {
            val texts = linkedSetOf<String>()
            val descriptions = linkedSetOf<String>()
            var collectedVisited = 0
            fun visit(node: NodeView, depth: Int, ownsNode: Boolean) {
                try {
                    if (collectedVisited >= 200 || depth > 12 || texts.size >= 4) return
                    collectedVisited++
                    if (node.className == "android.widget.TextView") {
                        (node.text ?: node.contentDescription)?.toString()?.trim()
                            ?.takeIf(String::isNotEmpty)?.let(texts::add)
                    } else if (node.className == "android.view.View" && descriptions.size < 4) {
                        // Buttons are left out: their labels (like counts) change while one video plays.
                        node.contentDescription?.toString()?.trim()?.takeIf(String::isNotEmpty)?.let(descriptions::add)
                    }
                    for (index in 0 until node.childCount.coerceAtMost(200)) {
                        if (collectedVisited >= 200 || texts.size >= 4) break
                        node.child(index)?.let { visit(it, depth + 1, true) }
                    }
                } finally {
                    if (ownsNode) node.recycle()
                }
            }
            visit(container, 0, false)
            return texts.ifEmpty { descriptions }.takeIf { it.isNotEmpty() }
                ?.joinToString("\u001f")
                ?.hashCode()
                ?.let(Integer::toHexString)
                .orEmpty()
        }

        val targetIds = when (surface) {
            GuardSurface.YOUTUBE -> youtubeIds
            GuardSurface.INSTAGRAM -> instagramIds
            GuardSurface.WHATSAPP_STATUS -> whatsappStatusIds
            GuardSurface.BROWSER_YOUTUBE, GuardSurface.BROWSER_INSTAGRAM -> emptySet()
        }
        // Browser accessibility trees and WhatsApp's activity-only fallback do not always expose a pager id.
        if (surface == GuardSurface.BROWSER_YOUTUBE || surface == GuardSurface.BROWSER_INSTAGRAM ||
            surface == GuardSurface.WHATSAPP_STATUS) {
            return try { collect(root) } finally { root.recycle() }
        }
        fun find(node: NodeView, depth: Int): String? {
            try {
                if (visited >= 400 || depth > 30) return null
                visited++
                val id = node.viewId.orEmpty()
                val localId = id.substringAfterLast('/')
                if (localId in targetIds && (id == localId || id.startsWith("$packageName:id/"))) return collect(node)
                for (index in 0 until node.childCount.coerceAtMost(400)) {
                    if (visited >= 400) break
                    val child = node.child(index) ?: continue
                    find(child, depth + 1)?.let { return it }
                }
                return null
            } finally {
                node.recycle()
            }
        }
        return find(root, 0).orEmpty()
    }

    private fun browserSurface(raw: String): GuardSurface? {
        val value = raw.trim()
        val uri = runCatching { URI(if ("://" in value) value else "https://$value") }.getOrNull() ?: return null
        if (uri.scheme !in setOf("https", "http")) return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        val path = uri.path.orEmpty()
        return when {
            (host == "youtube.com" || host.endsWith(".youtube.com")) &&
                (path == "/shorts" || path.startsWith("/shorts/")) -> GuardSurface.BROWSER_YOUTUBE
            (host == "instagram.com" || host.endsWith(".instagram.com")) &&
                (path == "/reels" || path.startsWith("/reels/") || path == "/reel" || path.startsWith("/reel/")) -> GuardSurface.BROWSER_INSTAGRAM
            else -> null
        }
    }
}
