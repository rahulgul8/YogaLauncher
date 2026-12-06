package `in`.tuwi.yogaphone.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.tuwi.yogaphone.BuildConfig
import `in`.tuwi.yogaphone.MainUiState
import `in`.tuwi.yogaphone.R
import `in`.tuwi.yogaphone.YogaApplication
import `in`.tuwi.yogaphone.data.AppModel
import `in`.tuwi.yogaphone.data.ThemeMode
import `in`.tuwi.yogaphone.guard.GuardPreferences
import `in`.tuwi.yogaphone.guard.GuardSurface
import `in`.tuwi.yogaphone.guard.ShortsDetector
import `in`.tuwi.yogaphone.guard.shortName
import `in`.tuwi.yogaphone.guard.YogaGuardService
import `in`.tuwi.yogaphone.review.FeedbackFeature
import `in`.tuwi.yogaphone.logic.SearchableApp
import `in`.tuwi.yogaphone.logic.rankAppSearch
import `in`.tuwi.yogaphone.pro.ProFeature
import `in`.tuwi.yogaphone.pro.ProGate
import `in`.tuwi.yogaphone.ui.theme.*
import `in`.tuwi.yogaphone.usage.UsageAccess
import `in`.tuwi.yogaphone.usage.UsageUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Bump to show the walkthrough again to everyone who finished an older one. */
const val ONBOARDING_VERSION = 4

/** What the walkthrough writes; every step goes straight to the existing settings. */
class OnboardingActions(
    val setHomeApps: (List<AppModel>) -> Unit,
    val setAllowance: (Int?) -> Unit,
    val setDistracting: (String, Boolean) -> Unit,
    val setTimeValue: (Boolean, String) -> Unit,
    val setHomeStyle: (`in`.tuwi.yogaphone.usage.HomeDisplayStyle) -> Unit,
    val setReminders: (Boolean) -> Unit,
    val setMindfulPause: (Boolean) -> Unit,
    val setGreyOverLimit: (Boolean) -> Unit,
    val setTheme: (ThemeMode) -> Unit,
    val setPalette: (`in`.tuwi.yogaphone.data.Palette) -> Unit,
    val finish: () -> Unit,
    /** Plans the break behind an onboarding chip; null hides that step. */
    val planBreak: ((BreakSlot) -> Unit)? = null,
    /** Monochrome app icons on or off (N1); null hides the switch. */
    val setShowIcons: ((Boolean) -> Unit)? = null,
)

/** Current settings, so replaying setup starts from what the person already chose. */
data class OnboardingInitial(
    val allowanceMinutes: Int?,
    val returning: Boolean,
    val timeValueOn: Boolean,
    val hourlyValue: String,
    val reminders: Boolean,
    val mindfulPause: Boolean,
    val greyOverLimit: Boolean,
    val previousVersion: Int = 0,
)

@Composable
fun OnboardingScreen(
    ui: MainUiState,
    usage: UsageUiState,
    isDistracting: (String) -> Boolean,
    isEssential: (String) -> Boolean,
    initial: OnboardingInitial,
    actions: OnboardingActions,
    replay: Boolean = false,
) {
    val context = LocalContext.current
    val app = context.applicationContext as YogaApplication
    val pro by app.proRepository.state.collectAsState()
    var resumed by remember { mutableIntStateOf(0) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumed++
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val usageGranted = remember(resumed) { UsageAccess.granted(context) }
    val youtube = remember(resumed) { installed(context, YOUTUBE) }
    val instagram = remember(resumed) { installed(context, INSTAGRAM) }
    val whatsapp = remember(resumed) { ShortsDetector.whatsappPackages.any { installed(context, it) } }
    val guardAvailable = BuildConfig.GUARD && ProGate.allows(ProFeature.SHORTS_BLOCKING, pro) && (youtube || instagram || whatsapp)
    var customise by rememberSaveable { mutableStateOf(false) }
    var pace by rememberSaveable { mutableStateOf(Pace.BALANCED) }
    val goals = remember { mutableStateListOf<String>() }
    LaunchedEffect(Unit) { goals.addAll(app.timeFor.goals.first().filterNot { it in goals }) }
    val steps = onboardingSteps(initial.previousVersion, replay, customise, breaksAvailable = actions.planBreak != null)
    var current by rememberSaveable { mutableStateOf(steps.first()) }
    val step = if (current in steps) current else steps.firstOrNull { it.ordinal > current.ordinal } ?: Step.PROMISE
    LaunchedEffect(step) { current = step }
    val index = steps.indexOf(step).coerceAtLeast(0)
    BackHandler(enabled = index > 0) { current = steps[index - 1] }
    val next: () -> Unit = { if (index < steps.lastIndex) current = steps[index + 1] else actions.finish() }
    val average = averageEligible(usage)
    val scope = rememberCoroutineScope()
    // v4 has no home-apps screen: a new home gets the suggestion, and it can be changed on home.
    LaunchedEffect(ui.drawerApps.isNotEmpty()) {
        if (ui.favoriteApps.isEmpty() && ui.drawerApps.isNotEmpty()) actions.setHomeApps(suggestedHomeApps(context, ui, usage, isDistracting))
    }

    Column(Modifier.fillMaxSize().padding(top = 8.dp, bottom = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = ScreenMargin, end = 8.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            ProgressHairline((index + 1f) / steps.size, Modifier.weight(1f))
            if (step != Step.PROMISE) YogaTextButton("Skip", actions.finish, muted = true)
        }
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                (slideInHorizontally(tween(320)) { w -> if (forward) w / 8 else -w / 8 } + fadeIn(tween(400)))
                    .togetherWith(slideOutHorizontally(tween(220)) { w -> if (forward) -w / 8 else w / 8 } + fadeOut(tween(180)))
            },
            modifier = Modifier.weight(1f),
            label = "onboarding",
        ) { shown ->
            val contentModifier = if (shown == Step.ALLOWANCE || shown == Step.FEEL) Modifier.fillMaxSize()
                    else Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            Column(contentModifier) {
                when (shown) {
                    Step.HELLO -> HelloStep(next)
                    Step.WHAT_FOR -> WhatForStep(goals) { scope.launch { app.timeFor.setGoals(goals.toList()) } }
                    Step.MIRROR -> MirrorStep(ui, usage, usageGranted)
                    Step.PACE -> PaceStep(pace, average, { pace = it }, { customise = true; current = Step.ALLOWANCE })
                    Step.ALLOWANCE -> AllowanceStep(ui, usage, isDistracting, isEssential, initial, actions)
                    Step.NUDGES -> InterventionsStep(initial, actions)
                    Step.FEEL -> FeelStep(next)
                    Step.BREAKS -> BreaksStep(actions)
                    Step.YOURS -> YoursStep(ui, usage, usageGranted, actions)
                    Step.SWITCH_ON -> SwitchOnStep(usage, youtube, instagram, whatsapp, guardAvailable, pace)
                    Step.PROMISE -> PromiseStep(goals, pace, average, initial.allowanceMinutes, actions.finish)
                }
            }
        }
        // The first and last screens finish with a hold, not a button; the pace step applies its plan on Continue.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = ScreenMargin).heightIn(min = 52.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (index > 0) YogaTextButton("Back", { current = steps[index - 1] }, muted = true) else Spacer(Modifier.width(1.dp))
            if (step != Step.HELLO && step != Step.PROMISE) YogaPrimaryButton("Continue", {
                if (step == Step.PACE && !customise) applyPace(pacePlan(pace, average.first, average.second), initial, actions)
                if (step == Step.PACE) scope.launch { app.timeFor.setPace(pace.name) }
                if (step == Step.WHAT_FOR) scope.launch { app.timeFor.setGoals(goals.toList()) }
                next()
            })
        }
    }
}

/** Writes a pace's settings, leaving anything already the same untouched (replays never overwrite silently). */
private fun applyPace(plan: PacePlan, initial: OnboardingInitial, actions: OnboardingActions) {
    if (plan.allowanceMinutes != initial.allowanceMinutes) actions.setAllowance(plan.allowanceMinutes)
    if (plan.pause != initial.mindfulPause) actions.setMindfulPause(plan.pause)
    if (plan.reminders != initial.reminders) actions.setReminders(plan.reminders)
    if (plan.greyOverLimit != initial.greyOverLimit) actions.setGreyOverLimit(plan.greyOverLimit)
}

/** Average minutes a day on allowance apps over the recorded days of the last week, and how many days that is. */
private fun averageEligible(usage: UsageUiState): Pair<Double, Int> {
    val snapshot = usage.snapshot
    val start = snapshot.date.minusDays(6).toString()
    val days = snapshot.knownDays.filter { it >= start && it <= snapshot.date.toString() }.toSet()
    val minutes = snapshot.allowanceWeek().filter { it.eligible && it.date in days }.sumOf { it.foregroundMinutes }
    return (if (days.isEmpty()) 0.0 else minutes.toDouble() / days.size) to days.size
}

@Composable
private fun ProgressHairline(fraction: Float, modifier: Modifier = Modifier) {
    val animated by androidx.compose.animation.core.animateFloatAsState(fraction, tween(420), label = "progress")
    val c = MaterialTheme.colorScheme
    Box(modifier.height(2.dp).background(c.outlineVariant, CircleShape)) {
        Box(Modifier.fillMaxWidth(animated.coerceIn(0f, 1f)).height(2.dp).background(c.primary, CircleShape))
    }
}

@Composable
private fun OnboardingImage(@DrawableRes id: Int, compact: Boolean = false) {
    val height = if (compact) 120.dp else if (LocalConfiguration.current.screenHeightDp < 700) 160.dp else 200.dp
    Image(painterResource(id), contentDescription = null,
        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary), contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenMargin).height(height))
}

@Composable
private fun ColumnScope.StepTitle(title: String, body: String? = null) {
    Column(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin).padding(top = 24.dp, bottom = 12.dp)) {
        Text(title, style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onBackground)
        if (body != null) Text(body, style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 14.dp))
    }
}

private fun reducedMotion(context: Context) =
    runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)

/** 1 · Hello: a tiny bodily commitment, and the first taste of "hold to open". */
@Composable
private fun ColumnScope.HelloStep(onBegin: () -> Unit) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1_000); now = System.currentTimeMillis() } }
    OnboardingImage(R.drawable.onboarding_welcome)
    Box(Modifier.padding(horizontal = ScreenMargin)) { BrandClock(now, onClick = {}, onLongClick = {}) }
    StepTitle("Your phone, on your terms.", "A calm home that gives you time back.")
    Spacer(Modifier.weight(1f))
    HoldToActionButton("Hold to begin", "Begin", enabled = true, reducedMotion = reducedMotion(context), holdMillis = 1_000,
        onHeld = onBegin, modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 12.dp))
}

private val TIME_FOR_CHOICES = listOf("Read", "Family", "Sleep", "Learn", "Move", "Create", "Rest")

/** 2 · What for: turns the reason someone came into a goal everything else points back to. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.WhatForStep(goals: MutableList<String>, onChanged: () -> Unit) {
    var custom by rememberSaveable { mutableStateOf("") }
    StepTitle("With an hour back each day, you'd…", "Pick up to three.")
    val choices = (TIME_FOR_CHOICES + goals.filterNot { it in TIME_FOR_CHOICES })
    androidx.compose.foundation.layout.FlowRow(Modifier.padding(horizontal = ScreenMargin, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { choice ->
            val selected = choice in goals
            YogaChip(choice, selected, onClick = {
                if (selected) goals.remove(choice) else if (goals.size < 3) goals.add(choice)
                onChanged()
            })
        }
    }
    YogaTextField(custom, { custom = it.take(30) }, label = "", placeholder = "Something else",
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = {
            val value = custom.trim().replaceFirstChar { it.uppercase() }
            if (value.isNotEmpty() && value !in goals && goals.size < 3) { goals.add(value); onChanged() }
            custom = ""
        }))
}

/** 3 · The mirror: Usage Access, then the week, then the year view. Hope after awareness, never blame. */
@Composable
private fun ColumnScope.MirrorStep(ui: MainUiState, usage: UsageUiState, granted: Boolean) {
    if (!granted) {
        OnboardingImage(R.drawable.onboarding_awareness)
        StepTitle("See your real week.", "Stays on this phone. Never sent anywhere.")
        UsageAccessCard()
        return
    }
    WeekStep(ui, usage)
    val context = LocalContext.current
    val known = usage.snapshot.knownDays.size.coerceAtLeast(1)
    val top = usage.snapshot.week.filter { it.eligible && it.packageName != context.packageName }
        .groupBy { it.packageName }.mapValues { (_, r) -> r.sumOf { it.foregroundMinutes } }.maxByOrNull { it.value } ?: return
    val days = daysPerYear(top.value.toDouble() / known)
    if (days < 2) return
    val label = (ui.drawerApps + ui.otherApps).firstOrNull { it.appPackage == top.key }?.displayLabel ?: usage.snapshot.appLabels[top.key] ?: "one app"
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(700); shown = true }
    AnimatedVisibility(shown, enter = fadeIn(tween(700)) + slideInVertically(tween(700)) { it / 4 }) {
        YogaCard(Modifier.padding(top = 12.dp)) {
            Text("At this pace, $days days a year on $label.", style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground)
            Text("Take back half and you keep ${days / 2} of them.", style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** 4 · Pick your pace: one decision instead of six; Customise opens the detailed steps. */
@Composable
private fun ColumnScope.PaceStep(pace: Pace, average: Pair<Double, Int>, onPick: (Pace) -> Unit, onCustomise: () -> Unit) {
    StepTitle("Pick your pace.", "Change it any time in Settings.")
    Pace.entries.forEach { option ->
        val plan = pacePlan(option, average.first, average.second)
        val selected = option == pace
        Surface(
            onClick = { onPick(option) },
            shape = MaterialTheme.shapes.medium,
            color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.background,
            border = androidx.compose.foundation.BorderStroke(if (selected) 1.5.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenMargin, vertical = 6.dp),
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(option.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f))
                    plan.allowanceMinutes?.let { Text("${formatAllowance(it)} a day", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary) }
                }
                option.lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)) }
                if (option == Pace.STRONG && selected) Text("Strict mode is in Settings if you want it.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
    YogaTextButton("Customise", onCustomise, Modifier.padding(horizontal = TextButtonInset), muted = true)
}

/** 5 · Feel it: the real pause on a pretend app, so the first real one is familiar. Nothing is recorded. */
@Composable
private fun ColumnScope.FeelStep(onDone: () -> Unit) {
    val context = LocalContext.current
    val guardPrefs = (context.applicationContext as YogaApplication).guardPrefs
    val guard by guardPrefs.preferences.collectAsState(initial = GuardPreferences())
    val scope = rememberCoroutineScope()
    var tried by rememberSaveable { mutableStateOf(false) }
    var outcome by rememberSaveable { mutableStateOf<String?>(null) }
    if (!tried) {
        StepTitle("Feel it.", "This is what opening a distracting app will be like.")
        Surface(onClick = { tried = true }, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 16.dp).fillMaxWidth()) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(YogaIcons.App, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(16.dp))
                Text("Tap to open “Instagram”", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            }
        }
        Text("Choose how the Shorts counter feels", style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 8.dp))
        CounterStylePicker(guard.style, guard.sound,
            onStyle = { value -> scope.launch { guardPrefs.update { it.copy(style = value) } } },
            onSound = { value -> scope.launch { guardPrefs.update { it.copy(sound = value) } } })
        outcome?.let { DoneLine(it) }
        return
    }
    val pretend = remember { AppModel("Instagram", "demo.instagram", null, android.os.Process.myUserHandle(), isDistracting = true) }
    Box(Modifier.weight(1f)) {
        MindfulDelayScreen(
            app = pretend, seconds = 5, duringFocus = false, costLine = "A practice run. Nothing opens.", allowanceLine = null,
            resistedToday = 0, choices = listOf(5, 10, 15), preselected = 10, recentPurposes = listOf("Reply to a message", "A short break"),
            onContinue = { _, _ -> tried = false; outcome = "That's all: a moment to choose."; onDone() },
            onGoBack = { tried = false; outcome = "Going back counts as a win." },
            demo = true,
        )
    }
}

/** 6 · Breaks are allowed: freedom planned in, so it never feels like a cage. Shown once planned breaks exist. */
@Composable
private fun ColumnScope.BreaksStep(actions: OnboardingActions) {
    var planned by rememberSaveable { mutableStateOf<String?>(null) }
    StepTitle("Breaks are allowed.", "Want a movie night? Plan it ahead, and Yoga steps aside.")
    YogaChipRow(Modifier.padding(top = 8.dp)) {
        BreakSlot.entries.forEach { slot ->
            YogaChip(slot.label, planned == slot.label, onClick = { planned = slot.label; actions.planBreak?.invoke(slot) })
        }
    }
    planned?.let { DoneLine("Planned: $it") } ?: YogaNote("Or plan one later from Focus settings.")
}

/** 7 · Make it yours: look, home display and icons on one screen. */
@Composable
private fun ColumnScope.YoursStep(ui: MainUiState, usage: UsageUiState, usageGranted: Boolean, actions: OnboardingActions) {
    LookStep(ui, actions)
    DisplayStep(usage, usageGranted, actions)
    actions.setShowIcons?.let { set ->
        var icons by remember { mutableStateOf(true) }
        YogaSwitchRow("App icons", icons, { icons = it; set(it) }, summary = "Small monochrome icons beside app names")
    }
}

/** 8 · Switch it on: one checklist, each row asking only when tapped. */
@Composable
private fun ColumnScope.SwitchOnStep(usage: UsageUiState, youtube: Boolean, instagram: Boolean, whatsapp: Boolean,
    guardAvailable: Boolean, pace: Pace) {
    val context = LocalContext.current
    val app = context.applicationContext as YogaApplication
    val scope = rememberCoroutineScope()
    var isDefault by remember { mutableStateOf(isDefaultHome(context)) }
    val homeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { isDefault = isDefaultHome(context) }
    var notifications by remember { mutableStateOf(Build.VERSION.SDK_INT < 33 ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) }
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifications = it }
    val modes = rememberOnResume { `in`.tuwi.yogaphone.quiet.GreyMode.hasAccess(context) }
    LaunchedEffect(modes) { if (modes && pace == Pace.STRONG) app.quietRepository.setDeviceWide(true) }
    StepTitle("Switch it on.", "Each one asks Android once. Later is fine too.")
    if (isDefault) DoneLine("Yoga is your home screen")
    else YogaRow("Make Yoga your home", summary = "Switch back any time",
        onClick = { runCatching { homeLauncher.launch(defaultHomeIntent(context)) } })
    if (notifications) DoneLine("Reminders can reach you")
    else YogaRow("Allow reminders", summary = "Near the end of the day's time",
        onClick = { if (Build.VERSION.SDK_INT >= 33) notify.launch(Manifest.permission.POST_NOTIFICATIONS) })
    if (pace == Pace.STRONG && `in`.tuwi.yogaphone.quiet.GreyMode.supported()) {
        if (modes) DoneLine("The phone can turn grey past your limit")
        else YogaRow("Let the phone turn grey", summary = "Android Modes access · silences nothing",
            onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) } })
    }
    if (guardAvailable) {
        YogaSection("Shorts, Reels and Status")
        BlocksStep(usage, youtube, instagram, whatsapp, compact = true)
    }
}

/** 9 · The promise: a small commitment, then home. */
@Composable
private fun ColumnScope.PromiseStep(goals: List<String>, pace: Pace, average: Pair<Double, Int>, currentAllowance: Int?, onCommit: () -> Unit) {
    val context = LocalContext.current
    val allowance = currentAllowance ?: pacePlan(pace, average.first, average.second).allowanceMinutes
    val back = minutesBack(average.first, allowance)
    val forWhat = `in`.tuwi.yogaphone.insights.TimeFor.phrase(goals)
    var committed by remember { mutableStateOf(false) }
    val ring by androidx.compose.animation.core.animateFloatAsState(if (committed) 1f else 0f, tween(900), label = "ring")
    LaunchedEffect(committed) { if (committed) { delay(1_100); onCommit() } }
    StepTitle("Your promise.")
    YogaCard(Modifier.padding(top = 8.dp)) {
        Text(buildString {
            append(back?.let { "${formatAllowance(it)} a day back" } ?: "Time back")
            if (forWhat.isNotEmpty()) append(" for ").append(forWhat)
            append(".")
        }, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
        Text(listOfNotNull(pace.title, allowance?.let { "${formatAllowance(it)} a day" }).joinToString(" · "),
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
        Box(Modifier.padding(top = 16.dp).fillMaxWidth().height(2.dp).background(MaterialTheme.colorScheme.outlineVariant, CircleShape)) {
            Box(Modifier.fillMaxWidth(ring).height(2.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
        }
    }
    Column(Modifier.padding(horizontal = ScreenMargin, vertical = 16.dp)) {
        listOf("Swipe up for every app", "Press and hold an app to change it", "Tap today's usage for the details").forEach {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp))
        }
    }
    Spacer(Modifier.weight(1f))
    HoldToActionButton(if (committed) "Here we go" else "Hold to begin", "Make the promise", enabled = !committed,
        reducedMotion = reducedMotion(context), holdMillis = 2_000,
        onHeld = {
            committed = true
            if (Build.VERSION.SDK_INT >= 29) runCatching { context.getSystemService(android.os.Vibrator::class.java)?.vibrate(
                android.os.VibrationEffect.createPredefined(android.os.VibrationEffect.EFFECT_TICK)) }
        },
        modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 12.dp))
}

@Composable
private fun DoneLine(text: String) {
    Row(Modifier.padding(horizontal = ScreenMargin, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).background(MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
            Icon(YogaIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
    }
}

/** Everyday apps for a new home: most used non-distracting apps, then calendar, gallery, maps, email and music. */
private fun suggestedHomeApps(context: Context, ui: MainUiState, usage: UsageUiState, isDistracting: (String) -> Boolean): List<AppModel> {
    val apps = ui.drawerApps.distinctBy { it.appPackage }
    val byPackage = apps.associateBy { it.appPackage }
    val mostUsed = usage.snapshot.week.groupBy { it.packageName }.mapValues { (_, r) -> r.sumOf { it.foregroundMinutes } }
        .entries.sortedByDescending { it.value }.map { it.key }.filter { !isDistracting(it) }
    // The dock already holds phone, messages, camera and browser, so suggest everyday apps instead.
    val inDock = resolveDock(context, List(`in`.tuwi.yogaphone.data.DOCK_SIZE) { `in`.tuwi.yogaphone.data.DOCK_DEFAULT }, apps)
        .mapNotNull { it.app?.appPackage }.toSet()
    val everyday = listOf(Intent.CATEGORY_APP_CALENDAR, Intent.CATEGORY_APP_GALLERY, Intent.CATEGORY_APP_MAPS,
        Intent.CATEGORY_APP_EMAIL, Intent.CATEGORY_APP_MUSIC).mapNotNull { category ->
        runCatching { context.packageManager.resolveActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category), 0)
            ?.activityInfo?.packageName }.getOrNull()
    }
    return (mostUsed + everyday).distinct().filter { it in byPackage && it !in inDock && it != context.packageName }
        .take(6).mapNotNull(byPackage::get)
}

@Composable
private fun ColumnScope.AllowanceStep(
    ui: MainUiState,
    usage: UsageUiState,
    isDistracting: (String) -> Boolean,
    isEssential: (String) -> Boolean,
    initial: OnboardingInitial,
    actions: OnboardingActions,
) {
    val app = LocalContext.current.applicationContext as YogaApplication
    val scope = rememberCoroutineScope()
    val startOn = initial.allowanceMinutes != null || !initial.returning
    var minutes by remember { mutableIntStateOf(initial.allowanceMinutes ?: allowancePrefill(usage)) }
    var enabled by remember { mutableStateOf(startOn) }
    var allowanceFeedback by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (startOn && initial.allowanceMinutes == null) app.reviewController.featureChanged(FeedbackFeature.ALLOWANCE, true)
    }
    val apps = ui.drawerApps.distinctBy { it.appPackage }.filterNot { isEssential(it.appPackage) }
    var distracting by remember { mutableStateOf(apps.filter { isDistracting(it.appPackage) }.map { it.appPackage }.toSet()) }
    // Write only what differs from today's setting, so replaying setup never overwrites a choice silently.
    LaunchedEffect(enabled, minutes) {
        val value = if (enabled) minutes else null
        if (value != initial.allowanceMinutes) actions.setAllowance(value)
    }
    var query by rememberSaveable { mutableStateOf("") }
    // Bound the scrolling header so search and the app list remain reachable on short screens.
    Column(Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.4f).dp)
        .verticalScroll(rememberScrollState())) {
        OnboardingImage(R.drawable.onboarding_allowance, compact = true)
        StepTitle("How much is enough?")
        YogaSwitchRow(if (enabled) "${formatAllowance(minutes)} a day" else "No allowance for now", enabled, {
            enabled = it
            scope.launch { if (app.reviewController.featureChanged(FeedbackFeature.ALLOWANCE, it)) allowanceFeedback = true }
        })
        if (allowanceFeedback) FeedbackQuestion(FeedbackFeature.ALLOWANCE,
            listOf("Too strict", "Numbers looked wrong", "Didn't need it")) { allowanceFeedback = false }
        if (enabled) Slider(
            minutes.toFloat(), { minutes = (it / 15).toInt() * 15 }, valueRange = 15f..240f, steps = 14,
            colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant, activeTickColor = MaterialTheme.colorScheme.primary.copy(alpha = 0f),
                inactiveTickColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0f)),
            modifier = Modifier.padding(horizontal = ScreenMargin),
        )
    }
    AppSearchField(query) { query = it }
    val visibleApps = if (query.isBlank()) apps.sortedByDescending { it.appPackage in distracting }
        else rankAppSearch(apps.map { SearchableApp(it.displayLabel, it) }, query)
    LazyColumn(Modifier.weight(1f)) {
        items(visibleApps, key = { "d:" + it.appPackage }) { app ->
            val checked = app.appPackage in distracting
            YogaCheckRow(app.displayLabel, checked) {
                distracting = if (checked) distracting - app.appPackage else distracting + app.appPackage
                actions.setDistracting(app.appPackage, !checked)
            }
        }
    }
}

private fun formatAllowance(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}

@Composable
private fun ColumnScope.DisplayStep(usage: UsageUiState, usageGranted: Boolean, actions: OnboardingActions) {
    StepTitle("How should today look?", "Your usage, right on home.")
    // Real numbers once there are any; until then the picker labels its previews "Sample".
    val numbers = if (usageGranted && usage.snapshot.available)
        homeUsageNumbers(usage.snapshot, usage.rules, java.time.LocalDate.now()) else null
    HomeDisplayPicker(usage.preferences.homeStyle, numbers, actions.setHomeStyle)
}

@Composable
private fun ColumnScope.InterventionsStep(initial: OnboardingInitial, actions: OnboardingActions) {
    val app = LocalContext.current.applicationContext as YogaApplication
    val scope = rememberCoroutineScope()
    var reminders by remember { mutableStateOf(initial.reminders) }
    var pause by remember { mutableStateOf(initial.mindfulPause) }
    var pauseFeedback by remember { mutableStateOf(false) }
    var grey by remember { mutableStateOf(initial.greyOverLimit) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        reminders = granted; actions.setReminders(granted)
    }
    OnboardingImage(R.drawable.onboarding_nudges)
    StepTitle("Start gently.")
    YogaSwitchRow("Reminders near my allowance", reminders, {
        reminders = it
        if (it && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS) else actions.setReminders(it)
    }, summary = "At 80% and past your allowance")
    YogaSwitchRow("A short pause before distracting apps", pause, {
        pause = it
        actions.setMindfulPause(it)
        scope.launch { if (app.reviewController.featureChanged(FeedbackFeature.PAUSE, it)) pauseFeedback = true }
    },
        summary = "A few seconds to choose on purpose")
    if (pauseFeedback) FeedbackQuestion(FeedbackFeature.PAUSE, listOf("Too slow", "Annoying", "Didn't help")) { pauseFeedback = false }
    YogaSwitchRow("Turn grey past my limit", grey, { grey = it; actions.setGreyOverLimit(it) },
        summary = "Colour returns tomorrow")
}

@Composable
private fun ColumnScope.LookStep(ui: MainUiState, actions: OnboardingActions) {
    var theme by remember { mutableStateOf(ui.preferences.themeMode) }
    var palette by remember { mutableStateOf(ui.preferences.palette) }
    StepTitle("Choose your look.")
    `in`.tuwi.yogaphone.ui.theme.PalettePicker(palette, theme, { palette = it; actions.setPalette(it) })
    YogaChipRow(Modifier.padding(top = 8.dp)) {
        ThemeModeChoices.forEach { (mode, label) -> YogaChip(label, theme == mode, { theme = mode; actions.setTheme(mode) }) }
    }
}

private const val YOUTUBE = "com.google.android.youtube"
private const val INSTAGRAM = "com.instagram.android"

private fun installed(context: Context, pkg: String): Boolean =
    runCatching { context.packageManager.getApplicationInfo(pkg, 0).enabled }.getOrDefault(false)

private fun duration(minutes: Long): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0L -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} m"
}

private fun allowancePrefill(usage: UsageUiState): Int {
    val snapshot = usage.snapshot
    val start = snapshot.date.minusDays(6).toString()
    val end = snapshot.date.toString()
    val days = snapshot.knownDays.filter { it >= start && it <= end }.toSet()
    val minutes = snapshot.allowanceWeek().filter { it.eligible && it.date in days }.sumOf { it.foregroundMinutes }
    return onboardingAllowancePrefill(if (days.isEmpty()) 0.0 else minutes.toDouble() / days.size, days.size)
}

@Composable
private fun AppSearchField(query: String, onQuery: (String) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    YogaTextField(query, onQuery, label = "", placeholder = "Search apps",
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { keyboard?.hide(); focus.clearFocus() }),
        leadingIcon = { Icon(YogaIcons.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
        trailingIcon = {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                if (query.isNotBlank()) IconButton(onClick = { onQuery("") }) {
                    Icon(YogaIcons.Close, contentDescription = "Clear search")
                }
            }
        },
    )
}

@Composable
private fun ColumnScope.WeekStep(ui: MainUiState, usage: UsageUiState) {
    val context = LocalContext.current
    val home = context.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
        ?.activityInfo?.packageName
    val totals = usage.snapshot.week.filterNot { it.packageName == context.packageName || it.packageName == home }
        .groupBy { it.packageName }.mapValues { (_, rows) -> rows.sumOf { it.foregroundMinutes } }
    StepTitle("Your last 7 days.")
    if (totals.isEmpty()) {
        YogaNote("Your numbers fill in as you use the phone.")
        return
    }
    Text(duration(totals.values.sum()), style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "lnum, tnum"),
        color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 16.dp))
    // Include both video apps when present, even if neither made the top three.
    val packages = (totals.entries.sortedByDescending { it.value }.take(3).map { it.key } +
        listOf(YOUTUBE, INSTAGRAM).filter { it in totals }).distinct()
    packages.forEach { pkg ->
        val label = (ui.drawerApps + ui.otherApps).firstOrNull { it.appPackage == pkg }?.displayLabel
            ?: usage.snapshot.appLabels[pkg] ?: pkg
        Row(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(duration(totals.getValue(pkg)), style = MaterialTheme.typography.bodyLarge,
                color = if (pkg == YOUTUBE || pkg == INSTAGRAM) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground)
        }
    }
}

@Composable
private fun ColumnScope.BlocksStep(usage: UsageUiState, youtube: Boolean, instagram: Boolean, whatsapp: Boolean, compact: Boolean = false) {
    val context = LocalContext.current
    val app = context.applicationContext as YogaApplication
    val preferences by app.guardPrefs.preferences.collectAsState(initial = GuardPreferences())
    val scope = rememberCoroutineScope()
    val owner = LocalLifecycleOwner.current
    var guardEnabled by remember { mutableStateOf(YogaGuardService.isEnabled(context)) }
    var wanted by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var disclosure by rememberSaveable { mutableStateOf(false) }
    var awaitingSettings by rememberSaveable { mutableStateOf(false) }
    var returnedFromSettings by rememberSaveable { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    var done by rememberSaveable { mutableStateOf<String?>(null) }
    suspend fun enable(surfaces: List<GuardSurface>) {
        app.guardPrefs.update { p -> p.copy(surfaces = p.surfaces + surfaces.associateWith { surface ->
            p.surface(surface).copy(enabled = true, allowanceMinutes = 0)
        }) }
        done = if (surfaces == listOf(GuardSurface.WHATSAPP_STATUS)) "Status is off. Chats and calls still work."
            else surfaces.joinToString(" and ") { it.shortName() } + " are off"
        // The global policy forbids asking while onboarding is showing; home evaluates this queued moment after setup.
        app.reviewController.queueOnboardingR1()
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                guardEnabled = YogaGuardService.isEnabled(context)
                if (awaitingSettings) {
                    awaitingSettings = false
                    returnedFromSettings = true
                    failed = !guardEnabled
                    if (guardEnabled) {
                        val surfaces = wanted.map(GuardSurface::valueOf)
                        wanted = arrayListOf()
                        if (surfaces.isNotEmpty()) scope.launch {
                            app.reviewController.featureChanged(FeedbackFeature.GUARD, true)
                            enable(surfaces)
                        }
                    }
                }
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    if (!compact) OnboardingImage(if (youtube) R.drawable.onboarding_shorts else R.drawable.onboarding_reels)
    if (!compact) StepTitle(if (whatsapp) "Shorts, Reels and Status" else "Keep videos. Lose the scroll.",
        if (whatsapp) "Turn off the scroll. Chats and calls still work." else "Shorts and Reels off. Everything else works.")
    val surfaces = buildList {
        if (youtube) add(GuardSurface.YOUTUBE)
        if (instagram) add(GuardSurface.INSTAGRAM)
        if (whatsapp) add(GuardSurface.WHATSAPP_STATUS)
    }
    surfaces.forEach { surface ->
        val isYoutube = surface == GuardSurface.YOUTUBE
        val isStatus = surface == GuardSurface.WHATSAPP_STATUS
        val packages = if (isStatus) ShortsDetector.whatsappPackages else setOf(if (isYoutube) YOUTUBE else INSTAGRAM)
        val rows = usage.snapshot.week.filter { it.packageName in packages }
        val name = if (isStatus) "WhatsApp" else if (isYoutube) "YouTube" else "Instagram"
        val settings = preferences.surface(surface)
        YogaSwitchRow(if (isStatus) "WhatsApp Status" else if (isYoutube) "YouTube Shorts" else "Instagram Reels",
            (!returnedFromSettings || guardEnabled) && settings.enabled && settings.allowanceMinutes == 0,
            { checked ->
                done = null
                failed = false
                if (!checked) {
                    wanted = ArrayList(wanted.filterNot { it == surface.name })
                    scope.launch { app.guardPrefs.update { p -> p.copy(surfaces = p.surfaces +
                        (surface to p.surface(surface).copy(enabled = false))) } }
                } else if (YogaGuardService.isEnabled(context)) {
                    guardEnabled = true
                    scope.launch { enable(listOf(surface)) }
                } else {
                    wanted = ArrayList((wanted + surface.name).distinct())
                    disclosure = true
                }
            }, summary = if (isStatus) "Chats and calls still work" +
                (if (rows.isNotEmpty()) " \u00b7 ${duration(rows.sumOf { it.foregroundMinutes })} on WhatsApp this week" else "")
                else if (rows.isNotEmpty()) "${duration(rows.sumOf { it.foregroundMinutes })} on $name this week"
                else if (isYoutube) "Regular videos still work" else "Posts and messages still work")
    }
    done?.let { DoneLine(it) }
    if (failed) {
        YogaNote("Yoga guard isn't on yet")
        Box(Modifier.padding(horizontal = ScreenMargin)) {
            YogaTextButton("Try again", { disclosure = true }, muted = true)
        }
    }
    if (disclosure) GuardDisclosureDialog(
        onConfirm = {
            disclosure = false
            awaitingSettings = true
            runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                .onFailure { awaitingSettings = false; failed = true }
        },
        onDismissRequest = { disclosure = false; wanted = arrayListOf(); failed = false },
    )
}
