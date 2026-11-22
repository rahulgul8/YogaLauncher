package `in`.tuwi.yogaphone

import android.app.Application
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
    val guardPrefs by lazy { `in`.tuwi.yogaphone.guard.GuardPrefs(this) }
    val learningPrefs by lazy { `in`.tuwi.yogaphone.guard.LearningPrefs(this) }
    val usagePrefs by lazy { UsagePrefs(this) }
    val usageRepository by lazy { UsageRepository(this, database, usagePrefs) }
    val urgentAccessRepository by lazy { UrgentAccessRepository(this) }
    override fun onCreate() { super.onCreate(); YogaCrashHandler.install(filesDir); proRepository; UsageWorker.schedule(this) }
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

