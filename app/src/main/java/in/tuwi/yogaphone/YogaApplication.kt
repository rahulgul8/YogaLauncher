package `in`.tuwi.yogaphone

import android.app.Application
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import `in`.tuwi.yogaphone.data.AppRepository
import `in`.tuwi.yogaphone.data.Prefs
import `in`.tuwi.yogaphone.data.db.YogaDatabase

import `in`.tuwi.yogaphone.crash.YogaCrashHandler
import `in`.tuwi.yogaphone.usage.UsagePrefs
import `in`.tuwi.yogaphone.usage.UsageRepository
import `in`.tuwi.yogaphone.usage.UsageWorker
import `in`.tuwi.yogaphone.usage.UrgentAccessRepository
import `in`.tuwi.yogaphone.focus.FocusPrefs
import `in`.tuwi.yogaphone.focus.FocusRepository
import `in`.tuwi.yogaphone.focus.BreakRepository

class YogaApplication : Application() {
    val reviewController by lazy { `in`.tuwi.yogaphone.review.ReviewController(this) }
    val updateController by lazy { `in`.tuwi.yogaphone.update.UpdateController(this) }
    val proRepository by lazy { `in`.tuwi.yogaphone.pro.ProRepository(this) }
    val introActions by lazy { `in`.tuwi.yogaphone.intro.IntroActions(this) }
    val introStore by lazy { `in`.tuwi.yogaphone.intro.IntroStore(this) }
    val introSignals by lazy { `in`.tuwi.yogaphone.intro.IntroSignalsReader(this) }
    val funnel by lazy { `in`.tuwi.yogaphone.analytics.FunnelStore(this) }
    val guardPrefs by lazy { `in`.tuwi.yogaphone.guard.GuardPrefs(this) }
    val walkRepository by lazy { `in`.tuwi.yogaphone.walk.WalkRepository(this, guardPrefs) }
    val learningPrefs by lazy { `in`.tuwi.yogaphone.guard.LearningPrefs(this) }
    val shopPrefs by lazy { `in`.tuwi.yogaphone.shop.ShopPrefs(this) }
    val learnPrefs by lazy { `in`.tuwi.yogaphone.learn.LearnPrefs(this) }
    val storyRepository by lazy { `in`.tuwi.yogaphone.story.StoryRepository(this) }
    val laterLedger by lazy { `in`.tuwi.yogaphone.later.LaterLedger(this) }
    val retrainPrefs by lazy { `in`.tuwi.yogaphone.retrain.RetrainPrefs(this) }
    val urgeLog by lazy { `in`.tuwi.yogaphone.weather.UrgeLog(this) }
    val weatherPrefs by lazy { `in`.tuwi.yogaphone.weather.WeatherPrefs(this) }
    val ninePrefs by lazy { `in`.tuwi.yogaphone.nine.NinePrefs(this) }
    /** 9:09 reports go nowhere until the founder approves the endpoint (ADR 0022). */
    val nineSink: `in`.tuwi.yogaphone.nine.NineSink? = null
    val usagePrefs by lazy { UsagePrefs(this) }
    val usageRepository by lazy { UsageRepository(this, database, usagePrefs) }
    val urgentAccessRepository by lazy { UrgentAccessRepository(this) }
    val wallpaperPrefs by lazy { `in`.tuwi.yogaphone.wallpaper.WallpaperPrefs(this) }
    val wallpaperController by lazy { `in`.tuwi.yogaphone.wallpaper.WallpaperController(this) }
    override fun onCreate() {
        super.onCreate(); YogaCrashHandler.install(filesDir); proRepository; UsageWorker.schedule(this)
        funnel.mark(`in`.tuwi.yogaphone.analytics.FunnelStep.OPENED)
        `in`.tuwi.yogaphone.wallpaper.WallpaperController.schedule(this)
        // A new look or light/dark choice re-renders the wallpaper once; unchanged lines are skipped by the controller.
        kotlinx.coroutines.MainScope().launch {
            combine(prefs.userPreferences.map { it.palette to it.themeMode }, proRepository.state) { look, pro -> look to pro.entitlement }
                .distinctUntilChanged().drop(1).collect { `in`.tuwi.yogaphone.wallpaper.WallpaperController.refreshSoon(this@YogaApplication) }
        }
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        `in`.tuwi.yogaphone.wallpaper.WallpaperController.refreshSoon(this)
    }
    val prefs by lazy { Prefs(this) }
    val database by lazy { YogaDatabase.create(this) }
    val appRepository by lazy { AppRepository(this, database, prefs) }
    val focusPrefs by lazy { FocusPrefs(this) }
    val timeFor by lazy { `in`.tuwi.yogaphone.insights.TimeFor(this) }
    val focusRepository by lazy { FocusRepository(this, database, focusPrefs) }
    val breakRepository by lazy { BreakRepository(this, database) }
    val insightsRepository by lazy { `in`.tuwi.yogaphone.insights.InsightsRepository(this, database) }
    val backupManager by lazy { `in`.tuwi.yogaphone.privacy.BackupManager(this, database) }
    val widgetRepository by lazy { `in`.tuwi.yogaphone.widgets.WidgetRepository(this, database) }
    val quietRepository by lazy { `in`.tuwi.yogaphone.quiet.QuietRepository(this, database) }
    val organizeRepository by lazy { `in`.tuwi.yogaphone.profiles.OrganizeRepository(this, database) }
}

