package `in`.tuwi.yogaphone

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import `in`.tuwi.yogaphone.data.Prefs
import `in`.tuwi.yogaphone.data.Palette
import `in`.tuwi.yogaphone.guard.*
import `in`.tuwi.yogaphone.pro.*
import `in`.tuwi.yogaphone.ui.ResistScreen
import `in`.tuwi.yogaphone.ui.shop.NightShopScreen
import `in`.tuwi.yogaphone.retrain.RetrainLauncher
import `in`.tuwi.yogaphone.retrain.RetrainLinks
import `in`.tuwi.yogaphone.shop.loadShop
import `in`.tuwi.yogaphone.ui.theme.YogaPhoneTheme
import `in`.tuwi.yogaphone.ui.theme.themeUsesDarkIcons
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import `in`.tuwi.yogaphone.walk.StepRate

class ResistActivity : ComponentActivity() {
    private var finishingChoice = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val surface = intent.getStringExtra(EXTRA_SURFACE)?.let { runCatching { GuardSurface.valueOf(it) }.getOrNull() }
        if (surface == null) { finish(); return }
        val app = application as YogaApplication
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { choose { app.guardPrefs.recordResisted(surface) } }
        })
        app.reviewController.recordInterruption()
        lifecycleScope.launch {
            val initialPrefs = app.guardPrefs.preferences.first()
            val user = Prefs(this@ResistActivity).userPreferences.first()
            val pro = app.proRepository.current()
            val strictWalkingOnly = initialPrefs.walkEnabled && initialPrefs.walkingOnly && app.walkRepository.isAvailable &&
                ProGate.allows(ProFeature.WALK_CUSTOM, pro)
            if (isStrict(initialPrefs, LocalDate.now()) && !strictWalkingOnly) { finish(); return@launch }
            val shopOn = app.shopPrefs.enabled.first()
            val shop = if (shopOn) loadShop(app, surface) else null
            setContent {
                val prefs by app.guardPrefs.preferences.collectAsState(initial = initialPrefs)
                val daily by app.guardPrefs.daily.collectAsState(initial = GuardDaily())
                val bank by app.guardPrefs.stepBank.collectAsState(initial = `in`.tuwi.yogaphone.walk.StepBank())
                val proState by app.proRepository.state.collectAsState(initial = pro)
                var permissionGranted by remember { mutableStateOf(app.walkRepository.hasPermission()) }
                val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                    permissionGranted = granted
                    lifecycleScope.launch {
                        app.guardPrefs.update { it.copy(walkPermissionDenied = !granted) }
                        if (granted) app.walkRepository.sample(force = true)
                    }
                }
                val custom = ProGate.allows(ProFeature.WALK_CUSTOM, proState)
                val rate = if (custom) StepRate(prefs.walkStepsPerBlock, prefs.walkMinutesPerBlock) else StepRate()
                val cap = if (custom) prefs.walkDailyCapMinutes else null
                val walkOnly = isStrict(prefs, LocalDate.now()) && prefs.walkingOnly && custom
                val darkIcons = themeUsesDarkIcons(user.themeMode)
                SideEffect {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { !darkIcons },
                        navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { !darkIcons })
                }
                YogaPhoneTheme(user.themeMode, if (ProGate.allows(ProFeature.LOOKS, pro)) user.palette else Palette.OBSIDIAN_BRASS) {
                    val walkBlock: (@Composable () -> Unit)? = if (app.walkRepository.isAvailable && prefs.walkEnabled && !prefs.walkPermissionDenied) {
                        { `in`.tuwi.yogaphone.ui.WalkToEarnBlock(bank, rate, cap, permissionGranted, { m -> chooseWalk(app, surface, m, rate, cap) }, {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                            else permissionGranted = true
                        }) }
                    } else null
                    if (shop != null && !walkOnly) {
                        val reasons by app.shopPrefs.recentReasons.collectAsState(initial = shop.reasons)
                        NightShopScreen(surface.shortName(), shop.cards, shop.dwells, shop.choices, shop.preselected, shop.costLine, reasons, walkBlock,
                            onLetterAnswered = { glyph, correct -> shop.answerLetter(app, lifecycleScope, glyph, correct) },
                            onSumAnswered = { correct -> lifecycleScope.launch { app.learnPrefs.recordSum(correct) } },
                            onLater = {
                                app.guardPrefs.recordResisted(surface)
                                app.laterLedger.add(surface)
                                runCatching { app.storyRepository.revealNext() }.getOrNull()
                            },
                            onClose = { finish() },
                            onPass = { minutes, reason -> choose {
                                app.guardPrefs.startPass(surface, minutes, System.currentTimeMillis())
                                app.laterLedger.cameBack()
                                reason?.let { app.shopPrefs.recordReason(it) }
                                RetrainLinks.forSurface(surface, app.retrainPrefs.topic.first())?.let { link ->
                                    if (RetrainLauncher.launch(this@ResistActivity, link)) app.retrainPrefs.recordLaunch()
                                }
                            } })
                    }
                    else ResistScreen(surface, daily, prefs.lastPassMinutes, bank, rate, cap,
                        walkAvailable = app.walkRepository.isAvailable && prefs.walkEnabled,
                        permissionGranted = permissionGranted,
                        permissionDenied = prefs.walkPermissionDenied,
                        walkingOnly = walkOnly,
                        onNotNow = { choose { app.guardPrefs.recordResisted(surface) } },
                        onPass = { minutes -> choose { app.guardPrefs.startPass(surface, minutes, System.currentTimeMillis()) } },
                        onWalkPass = { minutes -> chooseWalk(app, surface, minutes, rate, cap) },
                        onRequestPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                            else permissionGranted = true
                        })
                }
            }
            lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) {
                        app.walkRepository.sample(force = true)
                        delay(1_000)
                    }
                }
            }
        }
    }
    private fun chooseWalk(app: YogaApplication, surface: GuardSurface, minutes: Int, rate: StepRate, cap: Int?) = choose {
        check(app.guardPrefs.startWalkedPassAtRate(surface, minutes, System.currentTimeMillis(), rate, cap))
    }
    private fun choose(action: suspend () -> Unit) {
        if (finishingChoice || !lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) return
        finishingChoice = true
        lifecycleScope.launch {
            try { action(); finish() } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { finishingChoice = false }
        }
    }
    companion object { const val EXTRA_SURFACE = "guard_surface" }
}
