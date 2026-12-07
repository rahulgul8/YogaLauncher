package `in`.tuwi.yogaphone.guard

import `in`.tuwi.yogaphone.pro.*
import android.animation.ValueAnimator
import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.*
import android.content.pm.PackageManager
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.telecom.TelecomManager
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.compose.ui.graphics.toArgb
import `in`.tuwi.yogaphone.YogaApplication
import `in`.tuwi.yogaphone.data.Prefs
import `in`.tuwi.yogaphone.focus.FocusPreferences
import `in`.tuwi.yogaphone.focus.PassTimerFormat
import `in`.tuwi.yogaphone.focus.PausePass
import `in`.tuwi.yogaphone.focus.PausePassBudget
import `in`.tuwi.yogaphone.focus.frees
import `in`.tuwi.yogaphone.profiles.Categories
import `in`.tuwi.yogaphone.ui.theme.Tokens
import `in`.tuwi.yogaphone.ui.theme.specOf
import `in`.tuwi.yogaphone.usage.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.Currency
import kotlin.math.abs

/** Screen structure is inspected transiently, only for opted-in packages. Never logged or retained. */
class YogaGuardService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val requests = Channel<Unit>(Channel.CONFLATED)
    private val yoga get() = application as YogaApplication
    private val windows get() = getSystemService(WindowManager::class.java)
    private var preferences = GuardPreferences()
    private var foreground = ""
    private var foregroundActivity: String? = null
    private var obstructed = false
    private var keyboards = emptySet<String>()
    private var homePackages = emptySet<String>()
    private var cameraPackages = emptySet<String>()
    private fun refreshPackageRoles() {
        keyboards = getSystemService(InputMethodManager::class.java).inputMethodList.map { it.packageName }.toSet()
        homePackages = packagesFor(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))
        cameraPackages = packagesFor(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) + packagesFor(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
    }
    private var foregroundSince = 0L
    private var liveSuspended = false
    private var generation = 0
    private var inspect = false
    private var lastInspection = -1_000L
    private var lastRefresh = -60_000L
    private var snapshot: UsageSnapshot? = null
    private var urgentState = UrgentAccessState()
    private var urgentGrey = false
    private var urgentReminderPackage: String? = null
    private var lastUrgentReminderAt: Long? = null
    private var lastAllowanceCheck = -60_000L
    private var lastAllowancePackage = ""
    private var lastUrgentForeground = ""
    private var baselineSince = 0L
    private var detected: GuardSurface? = null
    private var watchInfo = WatchInfo()
    private var learningPreferences = LearningPreferences()
    private var focusPreferences = FocusPreferences()
    // Pause passes: counted use (see PausePassBudget) and the time-left timer.
    private var passes = emptyMap<String, PausePass>()
    private val localUsed = mutableMapOf<String, Pair<Long, Long>>() // pkg -> (pass expiresAt, used ms seen here)
    private val flushedUsed = mutableMapOf<String, Long>()
    private var passTickAt: Long? = null
    private var passTickPkg: String? = null
    private var passLastFlushAt = 0L
    private var passSuffix: String? = null
    private var timerView: PassTimerView? = null
    private var learningPro = false
    private var walkCustomPro = false
    private var learningNow = false
    private var learningTickAt: Long? = null
    private var focusGate = LearningFocusGate()
    private var gate = ShortsGate()
    private var shortsCounter = ShortsCounter()
    private var shortsFingerprint = ""
    private var shortsCountPending = true
    private var ticker: Job? = null
    private var pill: TextView? = null
    private var card: TextView? = null
    private var cardRemoval: Job? = null
    // True while the card explains a closed small window, which may be shown over the home screen.
    private var smallWindowCard = false
    private var counterIcon: CounterIconDrawable? = null
    private var counterSounds: CounterSounds? = null
    private var counterFlare: ValueAnimator? = null
    private var lastShortsTotal = 0
    private var lastAnimatedShortsTotal = -1
    private var collapsed = false
    private var pillAction: (() -> Unit)? = null
    private var pillY = 80
    private var registered = false
    private var overlayTokens: Tokens = specOf(`in`.tuwi.yogaphone.data.Palette.OBSIDIAN_BRASS).dark
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!serviceActive()) return
            // Never bridge a screen-off/locked interval with the local live-seconds clock.
            foregroundSince = SystemClock.elapsedRealtime()
            liveSuspended = true
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                generation++; detected = null; watchInfo = WatchInfo(); learningNow = false; learningTickAt = null; hidePill(); hideCard()
                gate.evaluate(null, SystemClock.elapsedRealtime(), today(), preferences.surfaces)
            }
            if (serviceActive()) requests.trySend(Unit)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        connected = true
        yoga.funnel.mark(`in`.tuwi.yogaphone.analytics.FunnelStep.GUARD_ON); yoga.funnel.active()
        refreshPackageRoles()
        val filter = IntentFilter().apply { addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_USER_PRESENT) }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(screenReceiver, filter, RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(screenReceiver, filter)
        registered = true
        scope.launch {
            // A service restart first removes its transient reason. The next foreground evaluation may reapply it.
            runCatching { yoga.quietRepository.setUrgentGreyscale(false) }
            UsageNotifications(this@YogaGuardService).cancelUrgentReminders()
            urgentState = yoga.urgentAccessRepository.current()
            launch { yoga.urgentAccessRepository.state.collect { urgentState = it; requests.trySend(Unit) } }
            learningPro = ProGate.allows(ProFeature.LEARNING_VIDEOS, yoga.proRepository.current())
            walkCustomPro = ProGate.allows(ProFeature.WALK_CUSTOM, yoga.proRepository.current())
            launch { yoga.proRepository.state.collect {
                learningPro = ProGate.allows(ProFeature.LEARNING_VIDEOS, it)
                walkCustomPro = ProGate.allows(ProFeature.WALK_CUSTOM, it)
                if (!ProGate.allows(ProFeature.VALUE_OF_TIME, it) && !learningOn() && detected == null) hidePill()
                restartTicker()
            } }
            launch { yoga.learningPrefs.preferences.collect {
                val wasOn = learningOn()
                learningPreferences = it
                if (learningOn() != wasOn) restartTicker()
                inspect = true; requests.trySend(Unit)
            } }
            launch { yoga.focusPrefs.passes.collect { updatePasses(it) } }
            launch { while (isActive) { runCatching { passTick() }; delay(if (timerView != null) 500 else 1_000) } }
            launch { yoga.focusPrefs.preferences.collect { p ->
                val wasEnabled = focusPreferences.pauseOutsideLaunches
                focusPreferences = p
                if (p.pauseOutsideLaunches && !wasEnabled) refreshPackageRoles()
            } }
            val storedDaily = yoga.guardPrefs.daily.first()
            gate = ShortsGate(storedDaily)
            shortsCounter = ShortsCounter(storedDaily)
            lastShortsTotal = storedDaily.watched.values.sum()
            lastAnimatedShortsTotal = lastShortsTotal
            counterSounds = CounterSounds(this@YogaGuardService)
            savedDaily = canonical(gate.daily)
            launch {
                yoga.guardPrefs.daily.distinctUntilChanged().collect { stored ->
                    // A delete/reset/import is authoritative, including while the service is connected.
                    if (canonical(stored) != savedDaily) {
                        gate = ShortsGate(stored)
                        shortsCounter = ShortsCounter(stored)
                        lastShortsTotal = stored.watched.values.sum()
                        lastAnimatedShortsTotal = lastShortsTotal
                        savedDaily = canonical(stored)
                        detected = null
                        shortsFingerprint = ""
                        shortsCountPending = true
                        inspect = true
                    }
                }
            }
            launch {
                kotlinx.coroutines.flow.combine(Prefs(this@YogaGuardService).userPreferences, yoga.proRepository.state) { preferences, pro ->
                    if (ProGate.allows(ProFeature.LOOKS, pro)) preferences.palette else `in`.tuwi.yogaphone.data.Palette.OBSIDIAN_BRASS
                }.distinctUntilChanged().collect { palette ->
                    overlayTokens = specOf(palette).dark
                    pill?.let(::styleOverlay)
                    card?.let(::styleOverlay)
                }
            }
            launch {
                yoga.guardPrefs.preferences.collect { p ->
                    generation++
                    preferences = p; pillY = p.positionY
                    if (!p.active && urgentGrey) {
                        urgentGrey = false
                        yoga.quietRepository.setUrgentGreyscale(false)
                        UsageNotifications(this@YogaGuardService).cancelUrgentReminders()
                    }
                    ticker?.cancel()
                    if (serviceActive()) {
                        refreshPackageRoles()
                        inspect = true
                        ticker = launch { while (isActive) { requests.trySend(Unit); delay(1_000) } }
                    } else {
                        detected = null; hidePill(); hideCard()
                        gate.evaluate(null, SystemClock.elapsedRealtime(), today(), p.surfaces)
                    }
                }
            }
            for (ignored in requests) {
                if (serviceActive()) runCatching { update() }.onFailure { hidePill(); hideCard() }
            }
        }
    }

    // Learning videos is opt-in: it acts only for Pro users who have added at least one channel.
    private fun learningOn() = learningPro && learningPreferences.channels.isNotEmpty()
    private fun serviceActive() = preferences.active || learningOn()
    private fun restartTicker() {
        ticker?.cancel()
        if (serviceActive()) {
            refreshPackageRoles()
            inspect = true
            ticker = scope.launch { while (isActive) { requests.trySend(Unit); delay(1_000) } }
        } else { hidePill(); hideCard() }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString() ?: return
        val activityClass = event.className?.toString()?.takeUnless {
            it.startsWith("android.widget.") || it.startsWith("android.view.")
        }
        if (!serviceActive() && !focusPreferences.pauseOutsideLaunches) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                if (pkg != foreground) foregroundActivity = null
                if (activityClass != null) foregroundActivity = activityClass
                foreground = pkg; foregroundSince = SystemClock.elapsedRealtime(); generation++; obstructed = false
            }
            return
        }
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            // Own accessibility overlays must not replace the app underneath them.
            if (pkg == packageName && (event.className?.toString().orEmpty().startsWith("android.widget.") ||
                event.className?.toString().orEmpty().startsWith("android.view."))) return
            val switched = pkg != foreground
            if (switched) refreshPackageRoles()
            if (pkg == "com.android.systemui" || pkg in keyboards) {
                obstructed = true; generation++; foregroundSince = SystemClock.elapsedRealtime(); liveSuspended = true; detected = null; hidePill(); hideCard()
                if (serviceActive()) requests.trySend(Unit)
                return
            }
            obstructed = false
            if (switched) {
                foregroundActivity = null
                foreground = pkg; foregroundSince = SystemClock.elapsedRealtime(); generation++
                detected = null; hidePill()
                if (focusPreferences.pauseOutsideLaunches) scope.launch { gateOutsideLaunch(pkg) }
            }
            if (activityClass != null) foregroundActivity = activityClass
            if (serviceActive()) { shortsCountPending = true; inspect = true; requests.trySend(Unit) }
        } else if (serviceActive() && event.eventType in setOf(
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
                AccessibilityEvent.TYPE_VIEW_SCROLLED,
            ) &&
            pkg == foreground) {
            // Some keyboards close without another activity/window-state event.
            obstructed = false
            shortsCountPending = true; inspect = true; requests.trySend(Unit)
        }
    }

    private fun updatePasses(next: Map<String, PausePass>) {
        passes = next
        localUsed.keys.retainAll(next.keys); flushedUsed.keys.retainAll(next.keys)
        next.forEach { (pkg, pass) ->
            val seen = localUsed[pkg]
            if (seen == null || seen.first != pass.expiresAt) { localUsed[pkg] = pass.expiresAt to pass.usedMs; flushedUsed[pkg] = pass.usedMs }
            else localUsed[pkg] = pass.expiresAt to maxOf(seen.second, pass.usedMs)
        }
    }

    private fun livePass(pkg: String, now: Long): PausePass? {
        val pass = passes[pkg] ?: return null
        val used = localUsed[pkg]?.takeIf { it.first == pass.expiresAt }?.second ?: pass.usedMs
        return pass.copy(usedMs = maxOf(used, pass.usedMs))
    }

    /** Counts foreground time against the pass of the app in front, and keeps the timer in step. Runs about once a second. */
    private suspend fun passTick() {
        val now = System.currentTimeMillis()
        val pkg = foreground
        val pass = livePass(pkg, now)
        val awake = getSystemService(PowerManager::class.java).isInteractive &&
            !getSystemService(KeyguardManager::class.java).isKeyguardLocked && !obstructed
        if (pass == null || !awake) {
            if (pass != null && !awake) flushPassUsage(force = true)
            passTickAt = null; passTickPkg = null; passSuffix = null; hideTimer()
            return
        }
        if (pass.counted) {
            val delta = if (passTickPkg == pkg) PausePassBudget.usageDelta(passTickAt, now) else 0L
            if (delta > 0) localUsed[pkg] = pass.expiresAt to (pass.usedMs + delta)
        }
        passTickAt = now; passTickPkg = pkg
        val current = livePass(pkg, now) ?: return
        flushPassUsage(force = false)
        if (!current.isActive(now)) {
            flushPassUsage(force = true)
            passSuffix = null; hideTimer()
            val label = runCatching {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault("this app")
            yoga.focusRepository.system().showPausePassDone(pkg, label, (current.budgetMs / 60_000L).toInt().coerceAtLeast(1))
            if (focusPreferences.pauseOutsideLaunches) gateOutsideLaunch(pkg)
            return
        }
        if (!focusPreferences.showPassTimer) { passSuffix = null; hideTimer(); return }
        val remaining = current.remainingMs(now)
        val text = PassTimerFormat.text(remaining)
        passSuffix = text
        if (pill != null) { hideTimer(); return }
        showTimer(text, PassTimerFormat.progress(remaining, current.budgetMs),
            PassTimerFormat.warmth(remaining, current.budgetMs), PassTimerFormat.pulsing(remaining), now)
    }

    private suspend fun flushPassUsage(force: Boolean) {
        val now = SystemClock.elapsedRealtime()
        if (!force && now - passLastFlushAt < 10_000) return
        passLastFlushAt = now
        for ((pkg, seen) in localUsed.toMap()) {
            val delta = seen.second - (flushedUsed[pkg] ?: 0L)
            if (delta > 0) { flushedUsed[pkg] = seen.second; yoga.focusPrefs.addPassUsage(pkg, delta) }
        }
    }

    private fun showTimer(text: String, progress: Float, warmth: Float, pulsing: Boolean, now: Long) {
        val animated = pulsing && Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
        val view = timerView ?: PassTimerView(this, overlayTokens).also { v ->
            timerView = v
            windows.addView(v, params(pillY).apply { flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE })
        }
        view.show(text, progress, warmth, if (animated) (now % 2_000L) / 2_000f else null)
    }

    private fun hideTimer() { timerView?.let { runCatching { windows.removeView(it) } }; timerView = null }

    private suspend fun gateOutsideLaunch(pkg: String) {
        val now = System.currentTimeMillis()
        val entry = yoga.database.appEntryDao().get(pkg)
        val classification = AppClassifier(this).classify(pkg, entry)
        val activeFocus = yoga.focusRepository.activeFocus.first()
        val focusPaused = activeFocus != null &&
            ProGate.allows(ProFeature.FOCUS, yoga.proRepository.current()) &&
            classification.distracting && pkg !in focusPreferences.focusAllowed
        val activeBreak = if (activeFocus == null) yoga.breakRepository.activeAtEpoch(now) else null
        val urgent = yoga.urgentAccessRepository.current().windows[pkg]
        if (foreground != pkg || !OutsideLaunchPolicy.shouldGate(
                pkg = pkg,
                now = now,
                ownPkg = packageName,
                homePackages = homePackages,
                keyboards = keyboards,
                isDistractingOrFocusPaused = classification.distracting || focusPaused,
                delayEnabled = focusPreferences.delayEnabled || focusPaused,
                delayOptOut = pkg in focusPreferences.delayOptOut && !focusPaused,
                hasPausePass = yoga.focusPrefs.hasActivePausePass(pkg, now),
                urgentLive = UrgentWindowPolicy.isLive(urgent, now),
                breakFrees = activeBreak?.frees(pkg, classification.distracting) == true,
                lastYogaLaunchAt = LaunchLedger.lastYogaLaunchAt(pkg),
                lastGateAt = LaunchLedger.lastGateAt(pkg),
            )) return
        LaunchLedger.recordGate(pkg, now)
        performGlobalAction(GLOBAL_ACTION_HOME)
        startActivity(Intent(this, `in`.tuwi.yogaphone.MainActivity::class.java)
            .setAction(`in`.tuwi.yogaphone.MainActivity.ACTION_GATE_APP)
            .putExtra(`in`.tuwi.yogaphone.MainActivity.EXTRA_GATE_PACKAGE, pkg)
            .putExtra(`in`.tuwi.yogaphone.MainActivity.EXTRA_LIMIT_TOKEN, `in`.tuwi.yogaphone.MainActivity.LIMIT_TOKEN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP))
    }

    private suspend fun update() {
        yoga.walkRepository.sample()
        val now = SystemClock.elapsedRealtime()
        // Some launchers (e.g. Motorola) send no window-state event when Home is pressed:
        // confirm the app in the active window on every tick.
        val active = rootInActiveWindow?.let { root -> root.packageName?.toString().also { recycle(root) } }
        if (active != null && active != foreground && active != "com.android.systemui" && active !in keyboards) {
            if (active !in homePackages) refreshPackageRoles()
            foregroundActivity = null
            foreground = active; foregroundSince = now; generation++; obstructed = false
            detected = null; hidePill(); inspect = true
        }
        val token = generation
        val pkg = foreground
        val enabled = preferences.surfaces.filterValues { it.enabled }.keys
        val screenOn = getSystemService(PowerManager::class.java).isInteractive
        val locked = getSystemService(KeyguardManager::class.java).isKeyguardLocked
        val inCall = getSystemService(AudioManager::class.java).mode.let { it == AudioManager.MODE_IN_CALL || it == AudioManager.MODE_IN_COMMUNICATION }
        // A short video left in picture-in-picture is still being watched, also behind a keyboard or the shade.
        val smallVideo = if (screenOn && !locked && !inCall) SmallWindows.shortVideo(smallWindows(), enabled) else null
        if (!screenOn || locked || inCall || (obstructed && smallVideo == null)) {
            foregroundSince = now
            liveSuspended = true
            detected = null; watchInfo = WatchInfo(); learningNow = false; learningTickAt = null; hidePill()
            if (!(smallWindowCard && screenOn && !locked)) hideCard()
            gate.evaluate(null, now, today(), preferences.surfaces)
            shortsCounter.evaluate(null, "", System.currentTimeMillis(), today())
            saveDailyIfChanged()
            return
        }
        if (liveSuspended) { foregroundSince = now; liveSuspended = false }
        val entry = yoga.database.appEntryDao().get(pkg)
        val classification = AppClassifier(this).classify(pkg, entry)
        val category = yoga.organizeRepository.categoryOf(pkg, "", entry)
        val focusSessionActive = yoga.focusRepository.activeFocus.first() != null
        val plannedBreak = if (focusSessionActive) null else yoga.breakRepository.activeAtEpoch(System.currentTimeMillis())
        val breakFreesApp = plannedBreak?.frees(pkg, classification.distracting) == true
        val sensitive = classification.essential || category == Categories.FINANCE || pkg in cameraPackages ||
            pkg == getSystemService(TelecomManager::class.java).defaultDialerPackage || pkg.contains("incall", true)
        if (token != generation) return
        val atHome = pkg == packageName || pkg in homePackages
        if (sensitive) { hidePill(); if (!(smallWindowCard && atHome)) hideCard(); detected = null; watchInfo = WatchInfo() }
        if (preferences.active) {
            if (pkg != lastUrgentForeground) {
                lastUrgentForeground = pkg
                urgentState = yoga.urgentAccessRepository.current()
            }
            val urgentWindow = urgentState.windows[pkg]
            val urgentDecision = UrgentWindowPolicy.decide(
                urgentState.windows.values,
                pkg,
                System.currentTimeMillis(),
                yoga.quietRepository.canWriteSecureSettings(),
                lastUrgentReminderAt,
            )
            if (urgentDecision.clearPackages.isNotEmpty()) {
                urgentState = urgentState.copy(windows = urgentState.windows - urgentDecision.clearPackages)
                yoga.urgentAccessRepository.clearWindows(urgentDecision.clearPackages)
            }
            if (urgentDecision.grey != urgentGrey) {
                urgentGrey = urgentDecision.grey
                yoga.quietRepository.setUrgentGreyscale(urgentGrey)
            }
            if (urgentDecision.remind) {
                val label = runCatching {
                    packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
                }.getOrDefault("this app")
                if (urgentReminderPackage != null && urgentReminderPackage != pkg) {
                    UsageNotifications(this).cancelUrgentReminder(urgentReminderPackage!!)
                }
                UsageNotifications(this).showUrgentReminder(pkg, label)
                urgentReminderPackage = pkg
                lastUrgentReminderAt = System.currentTimeMillis()
            } else if (urgentReminderPackage != null &&
                (urgentWindow == null || System.currentTimeMillis() < urgentWindow.until || urgentReminderPackage != pkg)) {
                UsageNotifications(this).cancelUrgentReminder(urgentReminderPackage!!)
                urgentReminderPackage = null
                lastUrgentReminderAt = null
            }

            val checkable = !sensitive && pkg != packageName && pkg !in homePackages &&
                pkg != "android" && pkg != "com.android.systemui" && pkg !in keyboards
            // Any urgent window owns the current stay. A live one bypasses the limit; after expiry the
            // app stays open and receives the intervention above until the person leaves.
            if (checkable && urgentWindow == null && !breakFreesApp &&
                (pkg != lastAllowancePackage || now - lastAllowanceCheck >= 60_000)) {
                lastAllowancePackage = pkg
                lastAllowanceCheck = now
                val fresh = yoga.usageRepository.check()
                snapshot = fresh
                baselineSince = SystemClock.elapsedRealtime()
                val block = AppLimitPolicy.blockingRule(pkg, category, fresh.evaluation)
                if (token != generation) return
                if (block != null) {
                    val label = fresh.appLabels[pkg] ?: runCatching {
                        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
                    }.getOrDefault("App")
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    startActivity(Intent(this, `in`.tuwi.yogaphone.MainActivity::class.java)
                        .setAction(`in`.tuwi.yogaphone.MainActivity.ACTION_TIME_UP)
                        .putExtra(`in`.tuwi.yogaphone.MainActivity.EXTRA_LIMIT_PACKAGE, pkg)
                        .putExtra(`in`.tuwi.yogaphone.MainActivity.EXTRA_LIMIT_LABEL, label)
                        .putExtra(`in`.tuwi.yogaphone.MainActivity.EXTRA_LIMIT_MINUTES, block.allowance)
                        .putExtra(`in`.tuwi.yogaphone.MainActivity.EXTRA_LIMIT_TOKEN, `in`.tuwi.yogaphone.MainActivity.LIMIT_TOKEN)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP))
                    hidePill(); hideCard()
                    return
                }
            }
        }
        // Keep the trailing content change, but never act on an obsolete detection while waiting.
        if (inspect && now - lastInspection < 500) return
        if (inspect && now - lastInspection >= 500) {
            inspect = false
            lastInspection = now
            val previousDetected = detected
            val detectionSurfaces = enabled + if (learningOn()) setOf(GuardSurface.YOUTUBE) else emptySet()
            detected = if (!sensitive && pkg in ShortsDetector.supportedPackages(detectionSurfaces)) {
                ShortsDetector.detectByClass(pkg, foregroundActivity, detectionSurfaces) ?: rootInActiveWindow?.let { root ->
                    if (root.packageName?.toString() == pkg) ShortsDetector.detect(pkg, AndroidNode(root), detectionSurfaces)
                    else { recycle(root); null }
                }
            } else null
            watchInfo = if (!sensitive && learningOn() && pkg == LearningDetector.YOUTUBE_PACKAGE) {
                rootInActiveWindow?.let { root ->
                    if (root.packageName?.toString() == pkg) LearningDetector.read(pkg, AndroidNode(root))
                    else { recycle(root); WatchInfo() }
                } ?: WatchInfo()
            } else WatchInfo()
            if (detected != previousDetected) shortsCountPending = true
            shortsFingerprint = if (detected != null && shortsCountPending) {
                rootInActiveWindow?.let { root ->
                    if (root.packageName?.toString() == pkg) ShortsDetector.fingerprint(pkg, AndroidNode(root), detected!!)
                    else { recycle(root); "" }
                }.orEmpty()
            } else if (detected == null) "" else shortsFingerprint
        }
        val learningEnabled = learningOn()
        // YouTube focus rules apply only with Learning videos on, as before breaks existed.
        val focusActive = learningEnabled && focusSessionActive
        val channelKey = watchInfo.channel?.let(LearningChannels::normalize)?.takeIf(String::isNotEmpty)
        val learningKeys = learningPreferences.channels.map(LearningChannel::key).toSet()
        learningNow = learningEnabled && detected != GuardSurface.YOUTUBE && LearningPolicy.isLearning(watchInfo, learningKeys)
        val focusDecision = if (pkg == LearningDetector.YOUTUBE_PACKAGE && learningEnabled) LearningFocusPolicy.decide(
            focusActive, detected == GuardSurface.YOUTUBE, watchInfo, channelKey, learningKeys,
            learningPreferences.allowYouTubeHomeDuringFocus) else YouTubeFocusAction.ALLOW
        val small = smallVideo.takeIf { detected == null }
        val watching = detected ?: small?.surface
        val surfaceSettings = if (focusActive && watching == GuardSurface.YOUTUBE) preferences.surfaces +
            (GuardSurface.YOUTUBE to preferences.surface(GuardSurface.YOUTUBE).copy(enabled = true, allowanceMinutes = 0))
            else preferences.surfaces
        // Focus keeps Shorts blocked even during a pass.
        val breakPasses = plannedBreak?.takeIf { it.includeShorts }?.let { value ->
            setOf(GuardSurface.YOUTUBE, GuardSurface.BROWSER_YOUTUBE, GuardSurface.INSTAGRAM, GuardSurface.BROWSER_INSTAGRAM)
                .associateWith { value.endMillis }
        }.orEmpty()
        val action = gate.evaluate(watching, now, today(), surfaceSettings,
            if (focusActive) emptyMap() else preferences.passUntil + breakPasses, System.currentTimeMillis())
        val focusAction = focusGate.evaluate(focusDecision != YouTubeFocusAction.ALLOW, now)
        updateLearningClock(now, learningNow, today())
        if (token != generation || !serviceActive()) return
        if (action != GateAction.NONE) yoga.funnel.mark(`in`.tuwi.yogaphone.analytics.FunnelStep.FIRST_BLOCK)
        val effectiveAction = if (action != GateAction.NONE) action else focusAction
        if (effectiveAction != GateAction.NONE) {
            if (action != GateAction.NONE) {
                shortsCounter.blocked(watching, today())
                shortsCountPending = false
            }
            // Back and Home do not reach a small window, so close the window itself.
            if (small != null) small.window.close()
            else performGlobalAction(if (effectiveAction == GateAction.HOME) GLOBAL_ACTION_HOME else GLOBAL_ACTION_BACK)
            // No card over a banking, camera or call screen that happens to be underneath.
            val cardAllowed = !sensitive || atHome
            if (action == GateAction.NONE) showLearningBlockCard(watchInfo.channel)
            else if (small == null || cardAllowed) watching?.let {
                showBlockCard(it, yoga.guardPrefs.consumeExpiredPass(it, System.currentTimeMillis()))
                smallWindowCard = small != null
            }
            // Verify the destination before the next decision (including first-screen/deep-link fallback).
            inspect = true
            hidePill()
            saveDailyIfChanged()
            return
        }
        // Behind a keyboard or the shade only the small window is judged: no pill or counting there.
        if (obstructed) { hidePill(); saveDailyIfChanged(); return }
        val surfaceAllowsPlayback = detected?.takeIf { it in enabled }?.let { surface ->
            val settings = surfaceSettings[surface] ?: return@let false
            val pass = !focusActive && preferences.passExpiry(surface) > System.currentTimeMillis()
            val allowance = settings.allowanceMinutes > 0 &&
                (gate.daily.usedMillis[surface] ?: 0L) < settings.allowanceMinutes.toLong() * 60_000
            settings.enabled && (pass || allowance)
        } ?: false
        // Gate action debouncing can return NONE between repeated Back/Home actions; that is still blocked playback.
        if (detected != null && !surfaceAllowsPlayback) {
            shortsCounter.blocked(detected, today())
            shortsCountPending = false
            saveDailyIfChanged()
            hidePill()
            return
        }
        if (detected == null) {
            shortsCounter.evaluate(null, "", System.currentTimeMillis(), today())
        } else if (shortsCountPending) {
            shortsCounter.evaluate(detected, shortsFingerprint, System.currentTimeMillis(), today())
            gate.updateWatched(shortsCounter.daily)
            shortsCountPending = false
        }
        saveDailyIfChanged()
        val shortsTotal = gate.daily.watched.values.sum()
        handleCounterIncrement(shortsTotal)
        // A pass still shows how long it has left (J2), now beside the day's count.
        val passLeft = detected?.let { preferences.passExpiry(it) - System.currentTimeMillis() }?.takeIf { it > 0 }
        val shortsText = detected?.let { "$shortsTotal Shorts today" + (passLeft?.let { " · ${(it + 59_999) / 60_000} min left" } ?: "") }
        val shortsAction: (() -> Unit)? = shortsText?.let {
            {
                startActivity(Intent(this, `in`.tuwi.yogaphone.MainActivity::class.java)
                    .setAction(`in`.tuwi.yogaphone.MainActivity.ACTION_SHORTS_TODAY)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP))
            }
        }
        fun showShortsOnly() {
            if (shortsText != null) showPill(shortsText, "$shortsTotal short videos watched today.", action = shortsAction,
                count = shortsTotal)
            else hidePill()
        }
        if (learningNow) {
            val seconds = yoga.learningPrefs.seconds(today(), LearningDetector.YOUTUBE_PACKAGE) + learningPendingMillis / 1_000
            showPill("Learning · ${seconds / 60} min", "Learning video, ${seconds / 60} minutes today.", calm = true)
            return
        }
        // "Count as learning": shown prominently when the title suggests study or work; otherwise only
        // when no live time-value pill would show, so it never hides the value pill.
        val offerChannel = watchInfo.channel?.takeIf { learningEnabled && watchInfo.isWatchPage }
        fun showOffer(prominent: Boolean) {
            val channel = offerChannel ?: return
            showPill(if (prominent) "Is this learning? · Count as learning" else "Count as learning · $channel",
                "Add $channel to learning channels.", calm = true, action = {
                scope.launch { yoga.learningPrefs.add(channel); showAddedCard(channel); inspect = true; requests.trySend(Unit) }
            })
        }
        fun idle() { if (shortsText != null) showShortsOnly() else if (offerChannel != null) showOffer(false) else hidePill() }
        if (offerChannel != null && learningPreferences.titleHints && LearningChannels.suggestsLearning(watchInfo.title)) {
            showOffer(true); return
        }
        if (!preferences.liveIndicator || !yoga.proRepository.allows(ProFeature.VALUE_OF_TIME)) { idle(); return }
        val usage = yoga.usagePrefs.preferences.first()
        if (!usage.timeValueEnabled || !yoga.insightsRepository.preferences.first().usageTracking ||
            yoga.usagePrefs.isSnoozed(today())) { idle(); return }
        val eligible = !classification.essential && (usage.counts == AllowanceCounts.ALL_EXCEPT_ESSENTIAL || classification.distracting)
        val allowed = OverlayPolicy.shouldShow(eligible, essential = classification.essential,
            dialer = pkg == getSystemService(TelecomManager::class.java).defaultDialerPackage || pkg.contains("incall", true),
            camera = pkg in cameraPackages, finance = category == Categories.FINANCE,
            inCall = inCall, locked = locked, screenOn = screenOn, ownApp = pkg == packageName,
            systemUi = pkg == "com.android.systemui" || pkg == "android", keyboard = pkg in keyboards, launcher = pkg in homePackages)
        if (!allowed) { idle(); return }
        if (now - lastRefresh >= 60_000) {
            lastRefresh = now
            snapshot = yoga.usageRepository.check()
            baselineSince = SystemClock.elapsedRealtime()
        }
        if (token != generation || !preferences.liveIndicator) return
        if (!yoga.usagePrefs.preferences.first().timeValueEnabled || !yoga.insightsRepository.preferences.first().usageTracking ||
            yoga.usagePrefs.isSnoozed(today())) { idle(); return }
        if (token != generation || !preferences.liveIndicator) return
        val data = snapshot?.takeIf { it.available && it.date.toString() == today() } ?: run { idle(); return }
        val seconds = ((SystemClock.elapsedRealtime() - maxOf(foregroundSince, baselineSince)) / 1_000).coerceAtLeast(0)
        val amount = BurnMeter.amount(preferences.startCounting, data.evaluation.overall,
            data.allowanceToday().filter { it.eligible }.sumOf { it.foregroundMinutes }, seconds, usage.hourlyAmount())
            ?: run { idle(); return }
        // Recheck sensitive state after the suspending usage refresh.
        if (getSystemService(KeyguardManager::class.java).isKeyguardLocked || !getSystemService(PowerManager::class.java).isInteractive ||
            getSystemService(AudioManager::class.java).mode in setOf(AudioManager.MODE_IN_CALL, AudioManager.MODE_IN_COMMUNICATION)) {
            foregroundSince = SystemClock.elapsedRealtime(); liveSuspended = true; hidePill(); return
        }
        val formatted = BurnMeter.format(amount, usage.hourlyAmount(), usage.currency)
        val currencyName = if (usage.currency == "INR") "rupees" else runCatching { Currency.getInstance(usage.currency).displayName }.getOrDefault(usage.currency)
        val valueText = if (preferences.style != GuardStyle.SIMPLE) "$formatted burning" else "$formatted of time past your limit"
        showPill(listOfNotNull(shortsText, valueText).joinToString(" \u00b7 "),
            (if (shortsText != null) "$shortsTotal short videos watched today. " else "") +
                "Time value past your limit, ${amount.setScale(BurnMeter.fractionDigits(usage.hourlyAmount(), usage.currency), java.math.RoundingMode.HALF_UP)} $currencyName. Illustrative, not money spent.",
            action = shortsAction, count = shortsTotal.takeIf { shortsText != null })
    }

    private suspend fun handleCounterIncrement(total: Int) {
        if (total <= lastShortsTotal) {
            if (total < lastShortsTotal) lastShortsTotal = total
            return
        }
        lastShortsTotal = total
        val previousMilestone = yoga.guardPrefs.milestoneLast(today())
        val milestone = CounterLogic.milestoneFor(total, previousMilestone)
        val sounds = counterSounds ?: CounterSounds(this).also { counterSounds = it }
        if (milestone != null) {
            yoga.guardPrefs.recordMilestone(today(), milestone)
            sounds.play(preferences.style, preferences.sound, milestone = true)
            showMilestoneCard(total)
        } else sounds.play(preferences.style, preferences.sound)
    }

    private suspend fun showMilestoneCard(count: Int) {
        hideCard()
        val usedMillis = gate.daily.usedMillis.values.sum()
        val minutes = if (usedMillis > 0) ((usedMillis + 30_000) / 60_000).toInt() else kotlin.math.round(count * .5).toInt()
        val styleLine = when (preferences.style) {
            GuardStyle.FIRE_HEAD -> "Your head's on fire"
            GuardStyle.MONEY_BURNING -> {
                val usage = yoga.usagePrefs.preferences.first()
                val amount = BurnMeter.amount(StartCounting.FROM_FIRST_MINUTE, null, minutes.toLong(), 0, usage.hourlyAmount())
                "${BurnMeter.format(amount ?: java.math.BigDecimal.ZERO, usage.hourlyAmount(), usage.currency)} of your time, burned"
            }
            GuardStyle.HEARTBEAT -> "Heart's racing"
            GuardStyle.BRAIN_MELT -> "Brain's melting"
            GuardStyle.SIMPLE -> "$count shorts today"
        }
        val detail = "$styleLine\n$count shorts \u00b7 about $minutes min\nTake 2 min off"
        val view = cardLabel(count.toString(), detail).apply {
            (text as? SpannableString)?.let { styled ->
                styled.setSpan(android.text.style.AbsoluteSizeSpan(34, true), 0, count.toString().length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                val buttonStart = styled.indexOf("Take 2 min off")
                if (buttonStart >= 0) {
                    styled.setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD), buttonStart, styled.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    styled.setSpan(ForegroundColorSpan(overlayTokens.accent.toArgb()), buttonStart, styled.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            contentDescription = "$count short videos watched today. $styleLine. Take 2 minutes off."
            val icon = CounterIconDrawable(preferences.style).apply {
                this.count = count
                val size = dp(76); setBounds(0, 0, size, size)
                if (Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f) start()
            }
            compoundDrawablePadding = dp(16)
            setCompoundDrawables(icon, null, null, null)
            setOnClickListener {
                startActivity(Intent(this@YogaGuardService, `in`.tuwi.yogaphone.MainActivity::class.java)
                    .setAction(`in`.tuwi.yogaphone.MainActivity.ACTION_PLAN_BREAK)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP))
                hideCard()
            }
            translationY = dp(80).toFloat(); alpha = 0f
        }
        card = view
        windows.addView(view, params(resources.displayMetrics.heightPixels - dp(230)))
        view.animate().translationY(0f).alpha(1f).setDuration(320).start()
        cardRemoval = scope.launch { delay(4_000); hideCard() }
    }

    // Updates arrive both from the 1 s ticker and from content-change events, so intervals are often
    // well under a second: accumulate milliseconds and write whole seconds in batches.
    private var learningPendingMillis = 0L
    private var learningPendingDate: String? = null
    private suspend fun updateLearningClock(now: Long, learning: Boolean, date: String) {
        val previous = learningTickAt
        learningTickAt = if (learning) now else null
        if (learningPendingDate != null && learningPendingDate != date) flushLearning(keepRemainder = false)
        if (learning && previous != null) {
            learningPendingDate = date
            learningPendingMillis += (now - previous).coerceIn(0, 2_000)
        }
        if (!learning) flushLearning(keepRemainder = false)
        else if (learningPendingMillis >= 15_000) flushLearning(keepRemainder = true)
    }
    private suspend fun flushLearning(keepRemainder: Boolean) {
        val date = learningPendingDate ?: return
        val seconds = learningPendingMillis / 1_000
        if (seconds > 0) yoga.learningPrefs.addSeconds(date, LearningDetector.YOUTUBE_PACKAGE, seconds)
        learningPendingMillis = if (keepRemainder) learningPendingMillis % 1_000 else 0
        if (!keepRemainder) learningPendingDate = null
    }

    private var savedDaily: GuardDaily? = null
    private fun canonical(value: GuardDaily) = value.copy(
        passes = emptyMap(), resisted = emptyMap(),
        blocks = GuardSurface.entries.associateWith { value.blocks[it] ?: 0 },
        usedMillis = GuardSurface.entries.associateWith { value.usedMillis[it] ?: 0L },
        watched = GuardSurface.entries.associateWith { value.watched[it] ?: 0 },
        watchedByHour = (0..23).associateWith { value.watchedByHour[it] ?: 0 })
    private suspend fun saveDailyIfChanged() {
        val next = canonical(gate.daily)
        if (savedDaily != next) {
            savedDaily = next
            yoga.guardPrefs.saveGateDaily(next)
            val blocks = next.blocks.values.sum()
            if (blocks >= 5 && snapshot == null) snapshot = runCatching { yoga.usageRepository.check() }.getOrNull()
            val over = snapshot?.evaluation?.overall?.state == RuleState.OVER
            // Usage time changes every tick; the review moment only cares about blocks and the limit.
            val report = Triple(next.date, blocks, over)
            if (report != reportedStrongDay) {
                reportedStrongDay = report
                yoga.reviewController.recordStrongBlockDay(next.date, blocks, over)
            }
        }
    }
    private var reportedStrongDay: Triple<String, Int, Boolean>? = null
    private fun smallWindows(): List<SmallWindow> = runCatching {
        getWindows().filter { it.isInPictureInPictureMode }.mapNotNull { window ->
            val root = window.root ?: return@mapNotNull null
            val pkg = root.packageName?.toString() ?: return@mapNotNull null
            SmallWindow(pkg, AndroidNode(root)) { window.root?.performAction(AccessibilityNodeInfo.ACTION_DISMISS) }
        }
    }.getOrDefault(emptyList())
    private fun today() = LocalDate.now().toString()
    private fun packagesFor(intent: Intent): Set<String> = packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY).map { it.activityInfo.packageName }.toSet()
    private fun params(y: Int) = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
        PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; this.y = y }
    private fun styleOverlay(view: TextView) {
        view.setTextColor(overlayTokens.text.toArgb())
        view.background = GradientDrawable().apply {
            setColor(overlayTokens.raised.toArgb())
            setStroke(1, overlayTokens.accent.toArgb())
            cornerRadius = dp(999).toFloat()
        }
        view.elevation = 0f
    }
    private fun label() = TextView(this).apply {
        textSize = 14f; setPadding(dp(14), dp(9), dp(14), dp(9))
        maxWidth = resources.displayMetrics.widthPixels - dp(32)
        styleOverlay(this)
    }
    /** Block card: a full-width rounded card with a bold headline and a muted detail line, unlike the one-line pill. */
    private fun cardLabel(headline: String, detail: String) = TextView(this).apply {
        val width = resources.displayMetrics.widthPixels - dp(32)
        minWidth = width; maxWidth = width
        textSize = 14f
        setPadding(dp(20), dp(16), dp(20), dp(12))
        setLineSpacing(dp(2).toFloat(), 1f)
        setTextColor(overlayTokens.text.toArgb())
        background = GradientDrawable().apply {
            setColor(overlayTokens.high.toArgb())
            setStroke(dp(1), overlayTokens.line.toArgb())
            cornerRadius = dp(20).toFloat()
        }
        val full = "$headline\n$detail"
        text = SpannableString(full).apply {
            setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, headline.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(android.text.style.AbsoluteSizeSpan(17, true), 0, headline.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(ForegroundColorSpan(overlayTokens.muted.toArgb()), headline.length + 1, full.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
    private fun dp(value: Int) =(value * resources.displayMetrics.density).toInt()
    private fun showPill(baseText: String, description: String, calm: Boolean = false, action: (() -> Unit)? = null,
        count: Int? = null) {
        val text = passSuffix?.let { "$baseText · $it" } ?: baseText
        pillAction = action
        val view = pill ?: label().also { v ->
            pill = v
            var downY = 0f; var startY = 0; var dragging = false
            v.setOnClickListener {
                val currentAction = pillAction
                if (currentAction != null) currentAction()
                else { collapsed = !collapsed; requests.trySend(Unit) }
            }
            v.setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> { downY = event.rawY; startY = pillY; dragging = false; true }
                    MotionEvent.ACTION_MOVE -> {
                        if (abs(event.rawY - downY) > ViewConfiguration.get(this).scaledTouchSlop) dragging = true
                        if (dragging) { pillY = (startY + event.rawY - downY).toInt().coerceIn(0, (resources.displayMetrics.heightPixels - v.height).coerceAtLeast(0)); windows.updateViewLayout(v, params(pillY)) }
                        true
                    }
                    MotionEvent.ACTION_UP -> { if (dragging) scope.launch { yoga.guardPrefs.update { it.copy(positionY = pillY) } } else v.performClick(); true }
                    MotionEvent.ACTION_CANCEL -> true
                    else -> false
                }
            }
            windows.addView(v, params(pillY))
        }
        view.setTextColor(if (calm) overlayTokens.accent.toArgb() else overlayTokens.text.toArgb())
        val showIcon = !calm && preferences.style != GuardStyle.SIMPLE
        val drawable = if (showIcon && counterIcon?.style == preferences.style) counterIcon else if (showIcon) {
            counterIcon?.stop()
            CounterIconDrawable(preferences.style).also { counterIcon = it }
        } else null
        drawable?.let {
            it.count = count ?: lastShortsTotal
            val size = dp(32)
            it.setBounds(0, 0, size, size)
            view.compoundDrawablePadding = dp(6)
        }
        view.setCompoundDrawables(drawable, null, null, null)
        view.text = if (collapsed) { if (calm) "Learning" else "" } else if (!calm && preferences.style != GuardStyle.SIMPLE) {
            SpannableString(text).apply {
                val start = text.lastIndexOf(" \u00b7 ").let { if (it < 0) 0 else it + 3 }
                val end = text.lastIndexOf(" burning").let { if (it < start) text.length else it }
                setSpan(ForegroundColorSpan(overlayTokens.ember.toArgb()), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        } else text
        view.contentDescription = description + if (action != null) " Tap to open. Drag to move." else if (collapsed) " Tap to expand." else " Tap to collapse. Drag to move."
        val animate = showIcon &&
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
        if (animate) drawable?.start() else drawable?.stop()
        if (!showIcon) { counterIcon?.stop(); counterIcon = null }
        val rollCount = count != null && count > 0 && count != lastAnimatedShortsTotal && animate
        if (rollCount) {
            lastAnimatedShortsTotal = count!!
            view.animate().cancel()
            view.translationY = dp(10).toFloat(); view.alpha = .35f
            view.animate().translationY(0f).alpha(1f).setDuration(250).start()
            counterFlare?.cancel()
            counterFlare = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 450
                addUpdateListener { drawable?.flare = it.animatedValue as Float }
                start()
            }
        } else view.alpha = 1f
    }
    private fun showBlockCard(surface: GuardSurface, expiredMinutes: Int? = null) {
        hideCard()
        yoga.reviewController.recordInterruption()
        if (expiredMinutes == null) scope.launch { runCatching { yoga.urgeLog.record() } }
        val name = surface.shortName()
        val headline = expiredMinutes?.let { "Your $it minutes are up" } ?: if (surface == GuardSurface.WHATSAPP_STATUS) "Status is off" else "$name are off"
        val available = if (surface == GuardSurface.WHATSAPP_STATUS) "Chats and calls still work" else "Regular videos still work"
        val count = (gate.daily.blocks[surface] ?: 0).let { if (it == 1) "once" else "$it times" }
        // Only where "Watch anyway" is not offered (strict mode): the card tap must never replace the way through.
        val strict = isStrict(preferences, LocalDate.now())
        val walkThrough = strict && walkCustomPro && preferences.walkEnabled && preferences.walkingOnly && yoga.walkRepository.isAvailable
        val offerBreak = surface != GuardSurface.WHATSAPP_STATUS && strict && !walkThrough &&
            `in`.tuwi.yogaphone.ui.BreakSuggestionLedger.claim(this, "guard")
        val detail = "$available \u00b7 Blocked $count today" + if (offerBreak) "\nPlan a break for a movie night" else ""
        card = cardLabel(headline, detail)
        windows.addView(card, params(dp(140)))
        fun keepVisible(millis: Long) {
            cardRemoval?.cancel()
            cardRemoval = scope.launch { delay(millis); hideCard() }
        }
        keepVisible(2_500)
        card?.let { view ->
            if (offerBreak) {
                view.setOnClickListener {
                    startActivity(Intent(this, `in`.tuwi.yogaphone.MainActivity::class.java)
                        .setAction(`in`.tuwi.yogaphone.MainActivity.ACTION_PLAN_BREAK)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP))
                    hideCard()
                }
                keepVisible(8_000)
                return@let
            }
            fun watchAnyway() {
                if (card !== view || (strict && !walkThrough)) return
                addWatchAnyway(view, overlayTokens.accent.toArgb(), dp(48)) {
                    startActivity(Intent(this, `in`.tuwi.yogaphone.ResistActivity::class.java)
                        .putExtra(`in`.tuwi.yogaphone.ResistActivity.EXTRA_SURFACE, surface.name)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION))
                    hideCard()
                }
                keepVisible(6_000)
            }
            if (walkThrough) watchAnyway()
            else if (strict || gate.daily.blocks.values.sum() == 1) {
                addBlockIntroduction(scope, yoga, view, surface, overlayTokens.accent.toArgb(),
                    isCurrent = { card === view }, keepVisible = { keepVisible(8_000) },
                    onUnavailable = { watchAnyway() })
            } else watchAnyway()
        }
    }
    private fun showLearningBlockCard(channel: String?) {
        hideCard()
        card = label().apply {
            text = "Not on your learning list" + if (channel != null) " · Add channel" else ""
            if (channel != null) setOnClickListener { scope.launch { yoga.learningPrefs.add(channel); showAddedCard(channel) } }
        }
        windows.addView(card, params(dp(140)))
        cardRemoval = scope.launch { delay(2_500); hideCard() }
    }
    private fun showAddedCard(channel: String) {
        hideCard()
        card = label().apply { text = "Added $channel" }
        windows.addView(card, params(dp(140)))
        cardRemoval = scope.launch { delay(2_000); hideCard() }
    }
    private fun hidePill() { counterFlare?.cancel(); counterFlare = null; counterIcon?.stop(); counterIcon = null; pillAction = null; pill?.let { runCatching { windows.removeView(it) } }; pill = null }
    private fun hideCard() { smallWindowCard = false; cardRemoval?.cancel(); cardRemoval = null; card?.compoundDrawables?.forEach { (it as? CounterIconDrawable)?.stop() }; card?.let { runCatching { windows.removeView(it) } }; card = null }
    override fun onInterrupt() {
        generation++; detected = null; hidePill(); hideCard(); hideTimer()
        scope.launch {
            urgentGrey = false
            yoga.quietRepository.setUrgentGreyscale(false)
            UsageNotifications(this@YogaGuardService).cancelUrgentReminders()
        }
    }
    override fun onDestroy() {
        connected = false
        if (registered) unregisterReceiver(screenReceiver)
        // Never wait here: the greyscale check reads Pro state, which is loaded on the main thread, so
        // blocking that thread hung the app until Android killed it.
        val quiet = yoga.quietRepository
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { runCatching { quiet.setUrgentGreyscale(false) } }
        runCatching { UsageNotifications(this).cancelUrgentReminders() }
        counterSounds?.release(); counterSounds = null
        scope.cancel(); requests.close(); hidePill(); hideCard(); hideTimer(); super.onDestroy()
    }

    private class AndroidNode(private val node: AccessibilityNodeInfo) : NodeView {
        override val viewId get() = node.viewIdResourceName
        override val className get() = node.className?.toString()
        override val text get() = node.text
        override val contentDescription get() = node.contentDescription
        override val childCount get() = node.childCount
        override fun child(index: Int): NodeView? = node.getChild(index)?.let(::AndroidNode)
        override fun recycle() = recycle(node)
    }
    companion object {
        /** True while the accessibility service is running, so passes can be counted by use. */
        @Volatile var connected = false
        private fun recycle(node: AccessibilityNodeInfo) { if (Build.VERSION.SDK_INT < 33) { @Suppress("DEPRECATION") node.recycle() } }
        fun isEnabled(context: Context): Boolean {
            val target = ComponentName(context, YogaGuardService::class.java)
            return Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                .orEmpty().split(':').any { ComponentName.unflattenFromString(it) == target }
        }
    }
}
