package `in`.tuwi.yogaphone.ui

import androidx.compose.foundation.layout.imePadding
import `in`.tuwi.yogaphone.pro.*
import android.content.Intent
import android.Manifest
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import `in`.tuwi.yogaphone.guard.*
import `in`.tuwi.yogaphone.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import `in`.tuwi.yogaphone.YogaApplication
import `in`.tuwi.yogaphone.review.FeedbackFeature

@Composable
internal fun rememberGuardDate(): String {
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) { owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
        while (true) { date = LocalDate.now().toString(); delay(1_000) }
    } }
    return date
}

@Composable
fun GuardSettingsScreen(prefs: GuardPrefs, timeValueEnabled: Boolean, onValueOfTime: () -> Unit,
    onLearning: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val p by prefs.preferences.collectAsState(initial = GuardPreferences())
    val daily by prefs.daily.collectAsState(initial = GuardDaily())
    val today = rememberGuardDate()
    val blocks = daily.blocks.takeIf { daily.date == today }.orEmpty()
    var enabled by remember { mutableStateOf(YogaGuardService.isEnabled(context)) }
    var lastEnabled by remember { mutableStateOf(enabled) }
    var guardFeedback by remember { mutableStateOf(false) }
    val review = (context.applicationContext as YogaApplication).reviewController
    val yoga = context.applicationContext as YogaApplication
    val access = LocalProAccess.current
    var stepPermission by remember { mutableStateOf(yoga.walkRepository.hasPermission()) }
    val stepPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        stepPermission = granted
        scope.launch {
            prefs.update { it.copy(walkPermissionDenied = !granted) }
            if (granted) yoga.walkRepository.sample(force = true)
        }
    }
    var disclosure by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, context) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) {
            stepPermission = yoga.walkRepository.hasPermission()
            if (stepPermission) scope.launch { prefs.update { it.copy(walkPermissionDenied = false) } }
            val next = YogaGuardService.isEnabled(context)
            if (next != lastEnabled) scope.launch {
                if (review.featureChanged(FeedbackFeature.GUARD, next)) guardFeedback = true
            }
            lastEnabled = next
            enabled = next
        } }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val todayDate = LocalDate.parse(today)
    val strictNow = isStrict(p, todayDate)
    // A "strict off" that has reached its day becomes plain preferences again.
    LaunchedEffect(p.strict, p.strictOffFrom, today) {
        if (strictEnded(p, todayDate)) prefs.update { it.copy(strict = false, strictOffFrom = null) }
    }
    var loosen by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var strictNote by remember { mutableStateOf(false) }
    fun updateSurface(surface: GuardSurface, transform: (SurfaceSettings) -> SurfaceSettings) {
        val previous = p.surface(surface)
        val next = transform(previous)
        val apply = { scope.launch { prefs.update { it.copy(surfaces = it.surfaces + (surface to transform(it.surface(surface)))) } }; Unit }
        when {
            !isLooser(previous, next) -> apply()
            strictNow -> strictNote = true
            else -> loosen = (if (!next.enabled) "Turn this block off?" else "Allow more each day?") to apply
        }
    }
    fun updateWalk(title: String, looser: Boolean, transform: (GuardPreferences) -> GuardPreferences) {
        val apply = { scope.launch { prefs.update(transform) }; Unit }
        when {
            !looser -> apply()
            strictNow -> strictNote = true
            else -> loosen = title to apply
        }
    }

    ResizeForKeyboard()
    YogaScreen("Shorts, Status and live time value", onBack, Modifier.imePadding()) {
        item {
            YogaRow("Yoga guard · ${if (enabled) "on" else "off"}", summary = "Optional accessibility service for live time value and Shorts, Reels and Status blocking")
            YogaTextButton(if (enabled) "Manage Yoga guard" else "Enable Yoga guard", {
                // Turning the guard off happens in Android settings; going there is the loosening step.
                if (enabled) loosen = "Turn Yoga guard off?" to { disclosure = true } else disclosure = true
            }, Modifier.padding(horizontal = TextButtonInset))
        }
        if (guardFeedback) item {
            FeedbackQuestion(FeedbackFeature.GUARD, listOf("Blocked too much", "Didn't block enough", "Something else broke")) { guardFeedback = false }
        }
        if (Build.VERSION.SDK_INT >= 33) item { YogaNote("If Yoga was not installed from Play, you may first need App info → ⋮ → Allow restricted settings.") }
        error?.let { message -> item { YogaNote(message) } }
        item { YogaSection("Live time value") }
        item { ProSwitchRow("Show live indicator over apps", ProFeature.VALUE_OF_TIME, p.liveIndicator, { value -> scope.launch { prefs.update { it.copy(liveIndicator = value) } } }) }
        item {
            YogaNote("Needs Yoga guard and Value of time. Illustrative, not money lost or spent. Hidden in sensitive apps, on calls, and while locked.")
            if (!timeValueEnabled) YogaNote("Value of time is currently off.")
            ProRow("Value, style and start counting", ProFeature.VALUE_OF_TIME, onClick = onValueOfTime)
        }
        item { YogaSection("Shorts, Reels and Status") }
        item {
            YogaSection("Shorts counter styles")
            CounterStylePicker(p.style, p.sound,
                onStyle = { value -> scope.launch { prefs.update { it.copy(style = value) } } },
                onSound = { value -> scope.launch { prefs.update { it.copy(sound = value) } } })
            YogaNote("Sound is off by default and respects silent, vibrate and media-volume settings.")
        }
        item { ProRow("Learning videos", ProFeature.LEARNING_VIDEOS, "Allow chosen YouTube channels without using allowance", onClick = onLearning) }
        item { YogaNote("Turn on only the surfaces you want Yoga to recognise. Regular videos still work. Browser detection is optional and off by default.") }
        item {
            YogaSection("When I open Shorts, Reels or Status")
            YogaRadioRow("Let me through after a pause", !p.strict, {
                // Leaving strict mode is a loosening: it waits until tomorrow.
                if (p.strict && p.strictOffFrom == null) scope.launch { prefs.update { it.copy(strictOffFrom = strictOffFrom(todayDate)) } }
            }, summary = "A wait that grows, then you choose 5, 10 or 15 minutes")
            YogaRadioRow("Never (strict)", p.strict && p.strictOffFrom == null, {
                scope.launch { prefs.update { it.copy(strict = true, strictOffFrom = null) } }
            }, summary = "No way through. Looser settings wait until strict mode ends")
            if (p.strict && p.strictOffFrom != null) {
                YogaNote("Strict mode ends tomorrow.")
                YogaTextButton("Keep strict mode", { scope.launch { prefs.update { it.copy(strictOffFrom = null) } } },
                    Modifier.padding(horizontal = TextButtonInset))
            }
            if (strictNote) YogaNote("Strict mode is on, so looser settings wait until it ends. Choose \"Let me through after a pause\" to end it tomorrow.")
        }
        if (yoga.walkRepository.isAvailable) {
            item { YogaSection("Earn your scroll") }
            item {
                YogaSwitchRow("Earn feed time by walking", p.walkEnabled, { value ->
                    scope.launch { prefs.update { it.copy(walkEnabled = value) } }
                }, summary = if (access.allows(ProFeature.WALK_CUSTOM))
                    "${p.walkStepsPerBlock} steps earns ${p.walkMinutesPerBlock} minutes" else "500 steps earns 10 minutes")
                if (p.walkEnabled && !stepPermission) {
                    val denied = p.walkPermissionDenied
                    YogaRow(if (denied) "Step permission in Android settings" else "Count my steps",
                        summary = "Steps stay on this phone.", onClick = {
                            if (denied) context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}")))
                            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) stepPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                            else stepPermission = true
                        })
                }
            }
            if (!access.allows(ProFeature.WALK_CUSTOM)) item {
                ProRow("Custom walking rate and cap", ProFeature.WALK_CUSTOM,
                    "Choose the steps, minutes and a daily cap", access.open)
            } else {
                item {
                    YogaSection("Steps per block")
                    YogaChipRow {
                        listOf(250, 500, 1000).forEach { value ->
                            YogaChip(value.toString(), p.walkStepsPerBlock == value, onClick = {
                                updateWalk("Make each block easier to earn?", value < p.walkStepsPerBlock) { it.copy(walkStepsPerBlock = value) }
                            })
                        }
                    }
                }
                item {
                    YogaSection("Minutes per block")
                    YogaChipRow {
                        listOf(5, 10, 15).forEach { value ->
                            YogaChip("$value min", p.walkMinutesPerBlock == value, onClick = {
                                updateWalk("Earn more feed time per block?", value > p.walkMinutesPerBlock) { it.copy(walkMinutesPerBlock = value) }
                            })
                        }
                    }
                }
                item {
                    YogaSection("Daily cap")
                    YogaChipRow {
                        listOf<Int?>(20, 30, 60, null).forEach { value ->
                            YogaChip(value?.let { "$it min" } ?: "Off", p.walkDailyCapMinutes == value, onClick = {
                                val previous = p.walkDailyCapMinutes ?: Int.MAX_VALUE
                                val next = value ?: Int.MAX_VALUE
                                updateWalk("Raise the daily feed-time cap?", next > previous) { it.copy(walkDailyCapMinutes = value) }
                            })
                        }
                    }
                    YogaSwitchRow("Walking only", p.walkingOnly, { value ->
                        updateWalk("Turn walking only off?", !value && p.walkingOnly) { it.copy(walkingOnly = value) }
                    }, summary = "In strict mode, walking keeps one way through")
                }
            }
        }
        item { YogaSection("The night shop") }
        item { NightShopSettings(yoga) }
        GuardSurface.entries.forEach { surface ->
            val setting = p.surface(surface)
            val label = when (surface) {
                GuardSurface.YOUTUBE -> "YouTube Shorts"
                GuardSurface.INSTAGRAM -> "Instagram Reels"
                GuardSurface.BROWSER_YOUTUBE -> "YouTube Shorts in browsers"
                GuardSurface.BROWSER_INSTAGRAM -> "Instagram Reels in browsers"
                GuardSurface.WHATSAPP_STATUS -> "WhatsApp Status"
            }
            item(key = surface.name) {
                YogaSwitchRow(label, setting.enabled, { value -> updateSurface(surface) { it.copy(enabled = value) } })
                if (setting.enabled) {
                    YogaChipRow {
                        YogaChip("Block", setting.allowanceMinutes == 0, onClick = { updateSurface(surface) { it.copy(allowanceMinutes = 0) } })
                        YogaChip("Allow daily", setting.allowanceMinutes > 0, onClick = { updateSurface(surface) { it.copy(allowanceMinutes = it.lastAllowanceMinutes) } })
                    }
                    if (setting.allowanceMinutes > 0) {
                        YogaChipRow {
                            listOf(5, 10, 15, 30).forEach { minutes ->
                                YogaChip("$minutes min", setting.allowanceMinutes == minutes,
                                    onClick = { updateSurface(surface) { it.copy(allowanceMinutes = minutes, lastAllowanceMinutes = minutes) } })
                            }
                        }
                        val used = if (daily.date == today) daily.usedMillis[surface] ?: 0L else 0L
                        YogaNote("${used / 60_000} of ${setting.allowanceMinutes} minutes used today")
                    }
                }
                YogaNote("Blocked ${blocks[surface] ?: 0} times today")
            }
        }
        item { YogaNote("Selected browser surfaces use the address bar in Chrome, Samsung Internet and Firefox. Recognition can change after app updates.") }
        item { YogaCard { YogaStat(blocks.values.sum().toString(), "Shorts, Reels and Status blocked today") } }
        val resisted = daily.resisted.takeIf { daily.date == today }.orEmpty().values.sum()
        if (resisted > 0) item { YogaNote("You said not now $resisted ${if (resisted == 1) "time" else "times"} today.") }
    }
    loosen?.let { (title, apply) ->
        LoosenSheet(title, resisted(daily, today).takeIf { it > 0 }?.let { "You said not now ${if (it == 1) "once" else "$it times"} today." },
            "change it", apply) { loosen = null }
    }
    if (disclosure) GuardDisclosureDialog(
        onConfirm = {
            disclosure = false
            runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                .onFailure { error = "Couldn't open accessibility settings. Open Android Settings → Accessibility → Yoga guard." }
        },
        onDismissRequest = { disclosure = false },
    )
}

private fun resisted(daily: GuardDaily, today: String) = daily.resisted.takeIf { daily.date == today }.orEmpty().values.sum()

@Composable
private fun NightShopSettings(yoga: YogaApplication) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shopOn by yoga.shopPrefs.enabled.collectAsState(initial = true)
    YogaSwitchRow("The night shop", shopOn, { value -> scope.launch { yoga.shopPrefs.setEnabled(value) } },
        summary = "A sleepy keeper, a short feed about you, and three knocks for the way through")
    if (!shopOn) return
    val learn by yoga.learnPrefs.settings.collectAsState(initial = `in`.tuwi.yogaphone.learn.LearnSettings())
    YogaSection("Learn while you wait")
    YogaChipRow {
        YogaChip("Off", learn.script == null, onClick = { scope.launch { yoga.learnPrefs.setScript(null) } })
        `in`.tuwi.yogaphone.learn.LearnScript.entries.forEach { script ->
            YogaChip(script.label, learn.script == script, onClick = { scope.launch { yoga.learnPrefs.setScript(script) } })
        }
    }
    YogaSwitchRow("Quick sums", learn.sums, { value -> scope.launch { yoga.learnPrefs.setSums(value) } })
    val topic by yoga.retrainPrefs.topic.collectAsState(initial = null)
    var draft by remember(topic) { mutableStateOf(topic.orEmpty()) }
    val recent = rememberRecentEntries("retrain_topic")
    fun save(value: String) {
        val clean = value.trim()
        draft = clean
        scope.launch { yoga.retrainPrefs.setTopic(clean.ifBlank { null }) }
        if (clean.isNotBlank()) recordRecentEntry(context, "retrain_topic", recent, clean)
    }
    YogaTextField(draft, { draft = it.take(40) }, "Way through opens a topic (experiment)", placeholder = "guitar, cooking, chess…",
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { save(draft) }))
    YogaChipRow {
        recent.value.filter { !it.equals(draft, true) }.take(3).forEach { r -> YogaChip(r, false, onClick = { save(r) }) }
        if (draft.trim() != topic.orEmpty()) YogaChip("Save", false, onClick = { save(draft) })
        if (topic != null) YogaChip("Turn off", false, onClick = { save("") })
    }
    YogaNote("After the way through, YouTube opens a search and Instagram a hashtag for this topic. An experiment: see whether your feed follows.")
}

/**
 * Without this Android slides the whole window up to show a focused field, and the screen runs under the
 * status bar. Only while the screen is open: other screens keep their own keyboard behaviour.
 */
@Composable
private fun ResizeForKeyboard() {
    val window = (LocalContext.current as? android.app.Activity)?.window ?: return
    DisposableEffect(window) {
        val before = window.attributes.softInputMode
        window.setSoftInputMode((before and android.view.WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or
            @Suppress("DEPRECATION") android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        onDispose { window.setSoftInputMode(before) }
    }
}
