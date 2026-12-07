package `in`.tuwi.yogaphone.ui.shop

import android.os.SystemClock
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** What the keeper is doing. Drawn, not illustrated, so every look tints him. */
enum class KeeperPose { ASLEEP, STIRRING, ASKING, GRINNING }

/** Three taps, each within this many milliseconds of the last, open the hatch. */
const val KNOCK_GAP_MILLIS = 1_200L
const val KNOCKS_TO_OPEN = 3

/**
 * The shop front: a lamp, a rolling shutter with a small hatch, and the keeper behind it.
 * [hatch] and [lift] run from 0 (closed) to 1 (open). Taps are knocks when [knockEnabled];
 * otherwise a tap only rattles the shutter and calls [onEarlyKnock].
 */
@Composable
fun ShopFront(
    pose: KeeperPose,
    hatch: Float,
    lift: Float,
    knockEnabled: Boolean,
    animated: Boolean,
    onKnocked: () -> Unit,
    onEarlyKnock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val shake = remember { Animatable(0f) }
    val ripple = remember { Animatable(1f) }
    var rippleAt by remember { mutableStateOf(Offset.Unspecified) }
    var knocks by remember { mutableIntStateOf(0) }
    var lastKnock by remember { mutableLongStateOf(0L) }
    val currentKnocked by rememberUpdatedState(onKnocked)
    val currentEarly by rememberUpdatedState(onEarlyKnock)
    LaunchedEffect(knockEnabled) { if (!knockEnabled) knocks = 0 }

    fun knock(at: Offset) {
        val now = SystemClock.elapsedRealtime()
        if (animated) scope.launch {
            shake.snapTo(0f)
            shake.animateTo(0f, keyframes { durationMillis = 220; 3f at 40; -3f at 90; 2f at 140; -1f at 190 })
        }
        if (animated && at != Offset.Unspecified) scope.launch { rippleAt = at; ripple.snapTo(0f); ripple.animateTo(1f, tween(420)) }
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (!knockEnabled) { currentEarly(); return }
        knocks = if (now - lastKnock <= KNOCK_GAP_MILLIS) knocks + 1 else 1
        lastKnock = now
        if (knocks >= KNOCKS_TO_OPEN) { knocks = 0; currentKnocked() }
    }

    val breath = if (animated) rememberInfiniteTransition(label = "shop").animateFloat(0f, 1f,
        infiniteRepeatable(tween(3_200, easing = LinearEasing)), label = "breath").value else 0f
    val lamp = c.tertiary
    val line = c.outline
    val slat = c.outlineVariant
    val face = c.onBackground
    val panel = c.surfaceContainer
    val inside = c.surfaceContainerHighest

    Box(modifier.fillMaxWidth().height(244.dp)
        .semantics(mergeDescendants = true) {
            contentDescription = when {
                lift > 0f -> "The shutter is going up"
                hatch > 0f -> "The hatch is open"
                knockEnabled -> "The shop is closed. Knock three times. ${knocks} of 3"
                else -> "The shop is closed. The keeper is asleep."
            }
            role = Role.Button
            onClick(label = "Knock") { knock(Offset.Unspecified); true }
        }
        .pointerInput(knockEnabled) { detectTapGestures(onTap = { knock(it) }) }) {
        Canvas(Modifier.fillMaxSize().offset(x = shake.value.dp)) {
            val frameTop = 46.dp.toPx()
            val frame = Rect(0f, frameTop, size.width, size.height)
            // Lamp and its glow.
            val lampCenter = Offset(size.width / 2, 22.dp.toPx())
            val flicker = if (animated) 0.85f + 0.15f * kotlin.math.sin(breath * 6.283f * 2) else 1f
            drawCircle(lamp.copy(alpha = 0.16f * flicker), 22.dp.toPx(), lampCenter)
            drawLine(line, Offset(lampCenter.x, 0f), lampCenter, 1.dp.toPx())
            drawCircle(lamp.copy(alpha = flicker), 5.dp.toPx(), lampCenter)
            // Frame and the shop inside (seen as the shutter lifts).
            drawRoundRect(panel, frame.topLeft, frame.size, CornerRadius(14.dp.toPx()))
            val opening = Rect(frame.left + 14.dp.toPx(), frame.top + 14.dp.toPx(), frame.right - 14.dp.toPx(), frame.bottom - 10.dp.toPx())
            drawRect(inside, opening.topLeft, opening.size)
            drawShelves(opening, line, lamp)
            // The shutter rolls up from the bottom.
            val shutterBottom = opening.top + opening.height * (1f - lift)
            clipRect(opening.left, opening.top, opening.right, shutterBottom) {
                drawRect(panel, opening.topLeft, Size(opening.width, opening.height))
                var y = opening.top + 9.dp.toPx()
                while (y < shutterBottom) {
                    drawLine(slat, Offset(opening.left, y), Offset(opening.right, y), 1.dp.toPx())
                    y += 9.dp.toPx()
                }
            }
            drawLine(line, Offset(opening.left, shutterBottom), Offset(opening.right, shutterBottom), 3.dp.toPx(), StrokeCap.Round)
            drawLine(line, Offset(size.width / 2 - 14.dp.toPx(), shutterBottom - 5.dp.toPx()),
                Offset(size.width / 2 + 14.dp.toPx(), shutterBottom - 5.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
            // The hatch, on the shutter, until the shutter has lifted past it.
            val hatchRect = Rect(Offset(size.width / 2 - 52.dp.toPx(), opening.top + opening.height * 0.30f), Size(104.dp.toPx(), 70.dp.toPx()))
            if (shutterBottom > hatchRect.bottom) {
                val windowBottom = hatchRect.top + hatchRect.height * hatch
                clipRect(hatchRect.left, hatchRect.top, hatchRect.right, windowBottom) {
                    drawRect(inside, hatchRect.topLeft, hatchRect.size)
                    drawRect(lamp.copy(alpha = 0.12f), hatchRect.topLeft, hatchRect.size)
                    drawKeeper(Offset(hatchRect.center.x, hatchRect.bottom - 4.dp.toPx()), pose, face, breath, animated)
                }
                // The hatch door slides up into the shutter.
                val doorTop = windowBottom
                if (doorTop < hatchRect.bottom) {
                    drawRect(panel, Offset(hatchRect.left, doorTop), Size(hatchRect.width, hatchRect.bottom - doorTop))
                    drawCircle(line, 2.5.dp.toPx(), Offset(hatchRect.right - 10.dp.toPx(), (doorTop + hatchRect.bottom) / 2))
                }
                drawRoundRect(line, hatchRect.topLeft, hatchRect.size, CornerRadius(4.dp.toPx()), style = Stroke(1.5.dp.toPx()))
                // Knock marks under the hatch.
                if (knockEnabled && hatch == 0f) for (i in 0 until KNOCKS_TO_OPEN) {
                    val dot = Offset(hatchRect.center.x + (i - 1) * 14.dp.toPx(), hatchRect.bottom + 16.dp.toPx())
                    if (i < knocks) drawCircle(lamp, 4.dp.toPx(), dot) else drawCircle(line, 4.dp.toPx(), dot, style = Stroke(1.dp.toPx()))
                }
            } else {
                drawKeeper(Offset(size.width / 2, opening.bottom - 6.dp.toPx()), pose, face, breath, animated)
            }
            drawRoundRect(line, frame.topLeft, frame.size, CornerRadius(14.dp.toPx()), style = Stroke(1.dp.toPx()))
            if (rippleAt != Offset.Unspecified && ripple.value < 1f)
                drawCircle(lamp.copy(alpha = 0.5f * (1f - ripple.value)), 8.dp.toPx() + 36.dp.toPx() * ripple.value, rippleAt, style = Stroke(2.dp.toPx()))
        }
        if (pose == KeeperPose.ASLEEP && hatch == 0f && lift == 0f) SleepyZs(animated, Modifier.align(Alignment.TopEnd).padding(top = 76.dp, end = 64.dp))
    }
}

@Composable
private fun SleepyZs(animated: Boolean, modifier: Modifier) {
    val t = if (animated) rememberInfiniteTransition(label = "zzz").animateFloat(0f, 1f,
        infiniteRepeatable(tween(2_400, easing = LinearEasing)), label = "z").value else 0.5f
    Box(modifier.size(48.dp, 56.dp)) {
        listOf(0f, 0.33f, 0.66f).forEachIndexed { i, phase ->
            val p = (t + phase) % 1f
            Text("z", style = if (i == 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (animated) 1f - p else 0.7f),
                modifier = Modifier.offset(x = (8 + i * 12).dp, y = (44 - p * 40).dp))
        }
    }
}

private fun DrawScope.drawShelves(r: Rect, line: Color, lamp: Color) {
    val stroke = 1.dp.toPx()
    for (k in 1..3) {
        val y = r.top + r.height * k / 4f
        drawLine(line.copy(alpha = 0.6f), Offset(r.left + 8.dp.toPx(), y), Offset(r.right - 8.dp.toPx(), y), stroke)
        var x = r.left + 16.dp.toPx() + k * 6.dp.toPx()
        var n = 0
        while (x < r.right - 24.dp.toPx()) {
            val h = (10 + (n * 7 + k * 5) % 9).dp.toPx()
            val w = (8 + (n * 3 + k) % 6).dp.toPx()
            drawRoundRect(if (n % 3 == 0) lamp.copy(alpha = 0.55f) else line.copy(alpha = 0.45f),
                Offset(x, y - h), Size(w, h), CornerRadius(2.dp.toPx()))
            x += w + 10.dp.toPx(); n++
        }
    }
}

/** Head and shoulders, bottom-centred at [base]. Line drawing in [ink]. */
private fun DrawScope.drawKeeper(base: Offset, pose: KeeperPose, ink: Color, breath: Float, animated: Boolean) {
    val s = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round)
    val bob = if (animated && pose == KeeperPose.ASLEEP) kotlin.math.sin(breath * 6.283f) * 1.5f else 0f
    val r = 20.dp.toPx()
    val head = Offset(base.x, base.y - 30.dp.toPx() + bob.dp.toPx())
    // Shoulders and collar.
    drawArc(ink, 200f, 140f, false, Offset(base.x - 34.dp.toPx(), base.y - 14.dp.toPx()), Size(68.dp.toPx(), 40.dp.toPx()), style = s)
    drawLine(ink, Offset(base.x - 6.dp.toPx(), base.y - 12.dp.toPx()), Offset(base.x, base.y - 6.dp.toPx()), s.width)
    drawLine(ink, Offset(base.x + 6.dp.toPx(), base.y - 12.dp.toPx()), Offset(base.x, base.y - 6.dp.toPx()), s.width)
    // Head, hair, ears.
    drawCircle(ink, r, head, style = s)
    drawArc(ink, 195f, 150f, false, Offset(head.x - r, head.y - r - 3.dp.toPx()), Size(2 * r, 2 * r), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
    drawArc(ink, 120f, 120f, false, Offset(head.x - r - 5.dp.toPx(), head.y - 4.dp.toPx()), Size(8.dp.toPx(), 10.dp.toPx()), style = s)
    drawArc(ink, -60f, 120f, false, Offset(head.x + r - 3.dp.toPx(), head.y - 4.dp.toPx()), Size(8.dp.toPx(), 10.dp.toPx()), style = s)
    val eyeY = head.y - 2.dp.toPx()
    val eyeDx = 7.dp.toPx()
    val eye = Size(8.dp.toPx(), 6.dp.toPx())
    fun closed(x: Float) = drawArc(ink, 20f, 140f, false, Offset(x - eye.width / 2, eyeY - eye.height / 2), eye, style = s)
    fun happy(x: Float) = drawArc(ink, 200f, 140f, false, Offset(x - eye.width / 2, eyeY - eye.height / 4), eye, style = s)
    fun open(x: Float) { drawLine(ink, Offset(x - 4.dp.toPx(), eyeY - 2.dp.toPx()), Offset(x + 4.dp.toPx(), eyeY - 2.dp.toPx()), s.width); drawCircle(ink, 1.8.dp.toPx(), Offset(x, eyeY + 1.dp.toPx())) }
    when (pose) {
        KeeperPose.ASLEEP -> { closed(head.x - eyeDx); closed(head.x + eyeDx) }
        KeeperPose.STIRRING -> { closed(head.x - eyeDx); open(head.x + eyeDx) }
        KeeperPose.ASKING -> { open(head.x - eyeDx); open(head.x + eyeDx) }
        KeeperPose.GRINNING -> { happy(head.x - eyeDx); happy(head.x + eyeDx) }
    }
    // Moustache.
    val m = head.y + 7.dp.toPx()
    drawArc(ink, 200f, 120f, false, Offset(head.x - 10.dp.toPx(), m - 2.dp.toPx()), Size(10.dp.toPx(), 7.dp.toPx()), style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
    drawArc(ink, 220f, 120f, false, Offset(head.x, m - 2.dp.toPx()), Size(10.dp.toPx(), 7.dp.toPx()), style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
    // Mouth.
    when (pose) {
        KeeperPose.GRINNING -> drawArc(ink, 10f, 160f, false, Offset(head.x - 8.dp.toPx(), m + 1.dp.toPx()), Size(16.dp.toPx(), 9.dp.toPx()), style = s)
        KeeperPose.ASKING -> drawCircle(ink, 2.5.dp.toPx(), Offset(head.x, m + 7.dp.toPx()), style = Stroke(1.5.dp.toPx()))
        else -> drawLine(ink, Offset(head.x - 3.dp.toPx(), m + 7.dp.toPx()), Offset(head.x + 3.dp.toPx(), m + 7.dp.toPx()), s.width)
    }
}
