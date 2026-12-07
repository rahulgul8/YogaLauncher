package `in`.tuwi.yogaphone.guard

/** One picture-in-picture window: whose it is, what it shows and how to close it. */
class SmallWindow(val packageName: String, val content: NodeView, val close: () -> Unit)

class SmallShortVideo(val window: SmallWindow, val surface: GuardSurface)

/**
 * A short video left in picture-in-picture keeps playing while another app is in front, so the guard
 * judges it like one on screen. Regular videos and apps the guard does not watch are left alone.
 */
object SmallWindows {
    fun shortVideo(windows: List<SmallWindow>, enabled: Set<GuardSurface>): SmallShortVideo? {
        val watched = ShortsDetector.supportedPackages(enabled)
        return windows.firstNotNullOfOrNull { window ->
            if (window.packageName !in watched) null
            else ShortsDetector.detect(window.packageName, window.content, enabled)?.let { SmallShortVideo(window, it) }
        }
    }
}
