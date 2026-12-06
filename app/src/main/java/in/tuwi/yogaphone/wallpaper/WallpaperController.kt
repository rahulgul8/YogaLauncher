package `in`.tuwi.yogaphone.wallpaper

import android.app.WallpaperManager
import android.content.res.Configuration
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import android.content.Context
import `in`.tuwi.yogaphone.YogaApplication
import `in`.tuwi.yogaphone.data.Palette
import `in`.tuwi.yogaphone.data.ThemeMode
import `in`.tuwi.yogaphone.insights.MorningNoteController
import `in`.tuwi.yogaphone.pro.ProFeature
import `in`.tuwi.yogaphone.pro.ProGate
import `in`.tuwi.yogaphone.ui.isDefaultHome
import `in`.tuwi.yogaphone.ui.theme.specOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Renders and sets Yoga's wallpapers. Does nothing unless the person opted in and Yoga is the default home. */
class WallpaperController(private val app: YogaApplication) {

    /** Re-render if the look, brightness or lock line changed since the last render. Returns true when a wallpaper was set. */
    suspend fun refresh(force: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        val state = app.wallpaperPrefs.current()
        if (!state.enabled || !isDefaultHome(app)) return@withContext false
        val prefs = app.prefs.userPreferences.first()
        val pro = app.proRepository.state.value
        val palette = if (ProGate.allows(ProFeature.LOOKS, pro)) prefs.palette else Palette.OBSIDIAN_BRASS
        val dark = when (prefs.themeMode) {
            ThemeMode.LIGHT, ThemeMode.GREYSCALE -> false
            ThemeMode.DARK -> true
            ThemeMode.FOLLOW_SYSTEM ->
                (app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
        val spec = specOf(palette)
        val tokens = if (dark) spec.dark else spec.light
        val line = if (state.lockLine) lockLine(state) else null
        val hash = hash("${palette.name}|$dark|$line")
        if (!force && hash == state.lastHash) return@withContext false
        val manager = WallpaperManager.getInstance(app)
        val home = WallpaperRenderer.home(tokens)
        val lock = WallpaperRenderer.lock(tokens, line)
        try {
            manager.setBitmap(home, null, false, WallpaperManager.FLAG_SYSTEM)
            manager.setBitmap(lock, null, false, WallpaperManager.FLAG_LOCK)
            app.wallpaperPrefs.setHash(hash)
        } finally { home.recycle(); lock.recycle() }
        true
    }

    private suspend fun lockLine(state: WallpaperState): String {
        val today = LocalDate.now()
        val note = runCatching { MorningNoteController(app).headlineForLockScreen() }.getOrNull()
        val left = if (state.allowanceLeft) runCatching {
            app.usageRepository.check().evaluation.overall?.remaining?.toInt()
        }.getOrNull() else null
        return LockLinePolicy.line(today, state.intention, state.intentionDate, note, left, state.allowanceLeft)
    }

    private fun hash(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }.take(16)

    companion object {
        private const val PERIODIC = "wallpaper_periodic"
        private const val NOW = "wallpaper_now"

        fun schedule(context: Context) {
            val work = WorkManager.getInstance(context)
            work.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WallpaperWorker>(6, TimeUnit.HOURS).build())
        }

        /** Run once soon: after a look, brightness, intention or setting change. */
        fun refreshSoon(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<WallpaperWorker>().build())
        }
    }
}

class WallpaperWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        (applicationContext as YogaApplication).wallpaperController.refresh()
        Result.success()
    } catch (_: Exception) { Result.retry() }
}
