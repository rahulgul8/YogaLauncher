package `in`.tuwi.yogaphone.ui

import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.tuwi.yogaphone.guard.*
import `in`.tuwi.yogaphone.resist.ResistanceLadder
import `in`.tuwi.yogaphone.ui.theme.*
import `in`.tuwi.yogaphone.walk.StepBank
import `in`.tuwi.yogaphone.walk.StepRate
import java.time.LocalDate
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ResistScreen(
    surface: GuardSurface,
    daily: GuardDaily,
    lastPassMinutes: Int?,
    stepBank: StepBank,
    stepRate: StepRate,
    dailyCapMinutes: Int?,
    walkAvailable: Boolean,
    permissionGranted: Boolean,
    permissionDenied: Boolean,
    walkingOnly: Boolean,
    onNotNow: () -> Unit,
    onPass: (Int) -> Unit,
    onWalkPass: (Int) -> Unit,
    onRequestPermission: () -> Unit,
) {
    val passes = surface.family().sumOf { daily.passes[it] ?: 0 }
    val choices = ResistanceLadder.choices(passes)
    var minutes by rememberSaveable(surface) { mutableIntStateOf(ResistanceLadder.preselect(lastPassMinutes, choices)) }
    val wait = ResistanceLadder.waitSeconds(ResistanceLadder.SHORTS_BASE_SECONDS, passes, ResistanceLadder.SHORTS_CAP_SECONDS)
    val deadline = rememberSaveable(surface) { SystemClock.elapsedRealtime() + wait * 1_000L }
    var remaining by remember { mutableIntStateOf(wait) }
    LaunchedEffect(deadline) {
        do {
            remaining = ((deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0) + 999).div(1_000).toInt()
            if (remaining > 0) delay(100)
        } while (remaining > 0)
    }
    val context = LocalContext.current
    val reducedMotion = remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    val owner = LocalLifecycleOwner.current
    var resumed by remember { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, _ -> resumed = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    BackHandler(onBack = onNotNow)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenMargin, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(24.dp))
            YogaEyebrow(surface.shortName())
            Text(if (walkingOnly) "Walk to earn it" else "Watch anyway?", style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.padding(top = 12.dp))
            if (!walkingOnly) {
                Box(Modifier.padding(vertical = 28.dp).size(176.dp), contentAlignment = Alignment.Center) {
                    ResistBreathingClock(!reducedMotion)
                    Text(if (remaining > 0) "$remaining" else "Breathe",
                        style = if (remaining > 0) MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "lnum, tnum") else MaterialTheme.typography.headlineMedium,
                        color = if (remaining > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite; contentDescription = if (remaining > 0) "$remaining seconds" else "Ready" })
                }
                Text("${ResistanceLadder.ordinal(passes + 1)} time today · blocked ${times(surface.family().sumOf { daily.blocks[it] ?: 0 })} · resisted ${times(surface.family().sumOf { daily.resisted[it] ?: 0 })}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "lnum, tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Text("For how long?", modifier = Modifier.padding(top = 24.dp), style = MaterialTheme.typography.titleMedium)
                YogaChipRow { choices.forEach { n -> YogaChip("$n min", minutes == n, { minutes = n }) } }
            }
            Spacer(Modifier.height(24.dp))
            if (walkAvailable && !permissionDenied) {
                WalkToEarnBlock(stepBank, stepRate, dailyCapMinutes, permissionGranted, onWalkPass, onRequestPermission)
                Spacer(Modifier.height(16.dp))
            }
            YogaPrimaryButton("Not now", onNotNow, Modifier.fillMaxWidth())
            if (!walkingOnly) {
                Spacer(Modifier.height(8.dp))
                HoldToWatch(minutes, remaining == 0 && resumed, onPass)
            }
        }
    }
}

@Composable
internal fun WalkToEarnBlock(
    storedBank: StepBank,
    rate: StepRate,
    cap: Int?,
    permissionGranted: Boolean,
    onUse: (Int) -> Unit,
    onRequestPermission: () -> Unit,
) {
    val bank = storedBank.takeIf { it.date == LocalDate.now().toString() } ?: StepBank()
    val progress = bank.progressToNext(rate)
    val balance = bank.balance(rate, cap)
    val earned = minOf(bank.earnedMinutes(rate), cap ?: Int.MAX_VALUE)
    YogaCard(Modifier.fillMaxWidth()) {
        Text("Walk to earn it", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                val outline = MaterialTheme.colorScheme.outlineVariant
                val fill = MaterialTheme.colorScheme.primary
                Canvas(Modifier.fillMaxSize().semantics { contentDescription = "${(progress.fraction * 100).toInt()} percent to the next block" }) {
                    val stroke = 5.dp.toPx()
                    drawCircle(outline, style = Stroke(stroke))
                    // Direct sensor progress has no animation, including when reduced motion is enabled.
                    drawArc(fill, -90f, 360f * progress.fraction, false, style = Stroke(stroke))
                }
                Text("${(progress.fraction * 100).toInt()}%", style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "lnum, tnum"))
            }
            Column(Modifier.padding(start = 16.dp).weight(1f)) {
                Text(if (earned == 0) "Nothing earned yet" else "Feed bank: $balance min earned · ${(rate.minutesPerBlock - balance).coerceAtLeast(0)} min left",
                    style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "lnum, tnum"))
                val shownSteps = if (progress.stepsNeeded == 0L) rate.stepsPerBlock.toLong() else bank.stepsToday % rate.stepsPerBlock
                Text("$shownSteps of ${rate.stepsPerBlock} steps", style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "lnum, tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (!permissionGranted) {
            YogaNote("Steps stay on this phone.")
            YogaPrimaryButton("Count my steps", onRequestPermission, Modifier.fillMaxWidth())
        } else if (balance >= rate.minutesPerBlock) {
            YogaPrimaryButton("Use ${rate.minutesPerBlock} min", { onUse(rate.minutesPerBlock) }, Modifier.fillMaxWidth())
        }
    }
}

private fun times(n: Int) = when (n) { 1 -> "once"; 2 -> "twice"; else -> "$n times" }

@Composable
private fun HoldToWatch(minutes: Int, enabled: Boolean, onPass: (Int) -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }
    val currentPass by rememberUpdatedState(onPass)
    val color = MaterialTheme.colorScheme.primary
    Surface(shape = CircleShape, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (!enabled) disabled()
                onClick(label = "Watch for $minutes minutes") { if (enabled) { currentPass(minutes); true } else false }
            }.pointerInput(enabled, minutes) {
                if (enabled) detectTapGestures(onPress = {
                    coroutineScope {
                        val hold = launch {
                            val start = SystemClock.elapsedRealtime()
                            while (true) {
                                progress = ((SystemClock.elapsedRealtime() - start).toFloat() / ResistanceLadder.HOLD_MILLIS).coerceIn(0f, 1f)
                                if (progress >= 1f) { currentPass(minutes); break }
                                delay(16)
                            }
                        }
                        try { tryAwaitRelease() } finally { hold.cancel(); progress = 0f }
                    }
                })
            }) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Hold to watch for $minutes min", style = MaterialTheme.typography.labelLarge,
                color = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant)
            Canvas(Modifier.fillMaxWidth().padding(top = 6.dp).height(2.dp)) {
                drawLine(color, Offset.Zero, Offset(size.width * progress, 0f), strokeWidth = size.height)
            }
        }
    }
}

@Composable
private fun ResistBreathingClock(animated: Boolean) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    val hand = MaterialTheme.colorScheme.primary
    val scale = if (animated) rememberInfiniteTransition(label = "breath").animateFloat(
        0.78f, 1f, infiniteRepeatable(tween(4_000), RepeatMode.Reverse), label = "scale").value else 1f
    Canvas(Modifier.fillMaxSize()) {
        val radius = size.minDimension / 2
        drawCircle(outline, radius = radius, style = Stroke(width = 1.dp.toPx()))
        drawCircle(outline.copy(alpha = .45f), radius = radius * scale, style = Stroke(width = 2.dp.toPx()))
        // The hand stays above the middle, where the count and "Breathe" sit.
        drawLine(hand, center.copy(y = center.y - radius * .46f), center.copy(y = center.y - radius * .74f), strokeWidth = 1.6.dp.toPx())
    }
}
