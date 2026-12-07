package `in`.tuwi.yogaphone.ui.shop

import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.tuwi.yogaphone.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One card in the feed that carries the wait. Built by the activity from on-phone data. */
sealed interface ShopCard {
    data class Today(val blocked: Int, val laters: Int, val cameBack: Int, val chapter: String?) : ShopCard
    data class Letter(val scriptLabel: String, val glyph: String, val sound: String, val options: List<String>) : ShopCard
    data class Sum(val question: String, val answer: Int, val options: List<Int>) : ShopCard
    data class Story(val chapter: String, val lastLine: String?, val revealed: Int, val total: Int) : ShopCard
    data class Note(val eyebrow: String, val text: String) : ShopCard
}

private enum class Stage { FEED, KNOCK, ASKING, OPENING, LATER }

/**
 * The night shop: the way-through screen (ADR 0021). The ladder's wait is carried by [cards] with
 * minimum [dwells] (seconds, same size). Knocking three times opens the hatch; the keeper asks
 * how long and what for; choosing runs [onPass]. [onLater] records the ticket and returns the
 * story line it unlocked; the screen shows it, then [onClose].
 */
@Composable
fun NightShopScreen(
    surfaceName: String,
    cards: List<ShopCard>,
    dwells: List<Int>,
    choices: List<Int>,
    preselected: Int,
    costLine: String,
    recentReasons: List<String>,
    walk: (@Composable () -> Unit)?,
    onLetterAnswered: (glyph: String, correct: Boolean) -> Unit,
    onSumAnswered: (correct: Boolean) -> Unit,
    onLater: suspend () -> String?,
    onClose: () -> Unit,
    onPass: (minutes: Int, reason: String?) -> Unit,
) {
    val context = LocalContext.current
    val animated = remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f }
    val scope = rememberCoroutineScope()
    var stage by rememberSaveable { mutableStateOf(Stage.FEED) }
    var minutes by rememberSaveable { mutableIntStateOf(preselected) }
    var reason by rememberSaveable { mutableStateOf("") }
    var laterLine by rememberSaveable { mutableStateOf<String?>(null) }
    var hint by remember { mutableStateOf<String?>(null) }
    val hatch = remember { Animatable(if (stage == Stage.ASKING) 1f else 0f) }
    val lift = remember { Animatable(0f) }
    val resumed = rememberResumed()
    BackHandler { if (stage == Stage.LATER) onClose() else if (stage != Stage.OPENING) scope.launch { laterLine = onLater(); stage = Stage.LATER } }

    val pose = when (stage) {
        Stage.FEED, Stage.LATER -> KeeperPose.ASLEEP
        Stage.KNOCK -> KeeperPose.STIRRING
        Stage.ASKING -> KeeperPose.ASKING
        Stage.OPENING -> KeeperPose.GRINNING
    }
    fun later() { if (stage != Stage.OPENING && stage != Stage.LATER) scope.launch { laterLine = onLater(); stage = Stage.LATER } }

    LaunchedEffect(stage) {
        when (stage) {
            Stage.ASKING -> if (animated) hatch.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) else hatch.snapTo(1f)
            Stage.OPENING -> {
                if (animated) { delay(500); hatch.animateTo(0f, tween(200)); lift.animateTo(1f, tween(700, easing = FastOutSlowInEasing)); delay(150) }
                onPass(minutes, reason.trim().ifBlank { null })
            }
            Stage.LATER -> { hatch.snapTo(0f); delay(4_500); onClose() }
            else -> {}
        }
    }
    LaunchedEffect(hint) { if (hint != null) { delay(2_500); hint = null } }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            YogaEyebrow(surfaceName)
            Text(when (stage) {
                Stage.FEED -> "The shop is closed"
                Stage.KNOCK -> "Knock three times"
                Stage.ASKING -> "“What do you need?”"
                Stage.OPENING -> "“All right. Go on.”"
                Stage.LATER -> "Later, then."
            }, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, start = ScreenMargin, end = ScreenMargin).semantics { liveRegion = LiveRegionMode.Polite })
            ShopFront(pose, hatch.value, lift.value,
                knockEnabled = stage == Stage.KNOCK && resumed, animated = animated,
                onKnocked = { stage = Stage.ASKING },
                onEarlyKnock = { if (stage == Stage.FEED) hint = "He's asleep. Read to the end first." },
                modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 12.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(stage, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) }, label = "stage") { s ->
                    when (s) {
                        Stage.FEED -> ShopFeed(cards, dwells, walk, onLetterAnswered, onSumAnswered) { stage = Stage.KNOCK }
                        Stage.KNOCK -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("That's everything.", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
                            Text("If you still need it, knock on the shutter.\n$costLine", style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 8.dp))
                            walk?.let { Spacer(Modifier.height(8.dp)); it() }
                        }
                        Stage.ASKING, Stage.OPENING -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            Text("For how long?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = ScreenMargin))
                            YogaChipRow { choices.forEach { n -> YogaChip("$n min", minutes == n, { minutes = n }) } }
                            YogaTextField(reason, { reason = it.take(60) }, "What for? (optional)", placeholder = "a recipe, a friend's video…")
                            if (recentReasons.isNotEmpty()) YogaChipRow {
                                recentReasons.forEach { r -> YogaChip(r, reason.equals(r, true), { reason = r }) }
                            }
                            Spacer(Modifier.height(12.dp))
                            YogaSecondaryButton("Open up for $minutes min", { if (stage == Stage.ASKING) stage = Stage.OPENING },
                                Modifier.fillMaxWidth().padding(horizontal = ScreenMargin), enabled = stage == Stage.ASKING && resumed)
                        }
                        Stage.LATER -> Column(Modifier.fillMaxSize().padding(horizontal = ScreenMargin), horizontalAlignment = Alignment.CenterHorizontally) {
                            val line = laterLine
                            if (line != null) {
                                YogaEyebrow("The next line")
                                Text("“$line”", style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic),
                                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
                            } else Text("The keeper goes back to sleep.", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        }
                    }
                }
                hint?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)) }
            }
            if (stage == Stage.LATER) YogaPrimaryButton("Close", onClose, Modifier.fillMaxWidth().padding(horizontal = ScreenMargin))
            else YogaPrimaryButton("Later", ::later, Modifier.fillMaxWidth().padding(horizontal = ScreenMargin), enabled = stage != Stage.OPENING)
        }
    }
}

@Composable
private fun ShopFeed(
    cards: List<ShopCard>,
    dwells: List<Int>,
    walk: (@Composable () -> Unit)?,
    onLetterAnswered: (String, Boolean) -> Unit,
    onSumAnswered: (Boolean) -> Unit,
    onDone: () -> Unit,
) {
    val count = cards.size.coerceAtMost(dwells.size)
    if (count == 0) { LaunchedEffect(Unit) { onDone() }; return }
    val pager = rememberPagerState { count }
    var unlocked by rememberSaveable { mutableIntStateOf(0) } // pages fully read
    var progress by remember { mutableFloatStateOf(0f) }
    val current = pager.currentPage
    LaunchedEffect(current) {
        if (current < unlocked) { progress = 1f; return@LaunchedEffect }
        val total = dwells[current].coerceAtLeast(0) * 1_000L
        val start = SystemClock.elapsedRealtime()
        while (true) {
            val elapsed = SystemClock.elapsedRealtime() - start
            progress = if (total == 0L) 1f else (elapsed.toFloat() / total).coerceIn(0f, 1f)
            if (elapsed >= total) break
            delay(50)
        }
        unlocked = maxOf(unlocked, current + 1)
        if (current == count - 1) onDone()
    }
    Column(Modifier.fillMaxSize()) {
        VerticalPager(pager, Modifier.weight(1f).fillMaxWidth(), userScrollEnabled = current < unlocked,
            contentPadding = PaddingValues(vertical = 4.dp), pageSpacing = 12.dp) { page ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                FeedCard(cards[page], walk, onLetterAnswered, onSumAnswered)
            }
        }
        val c = MaterialTheme.colorScheme
        Row(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${current + 1} of $count", style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "lnum, tnum"), color = c.onSurfaceVariant)
            Canvas(Modifier.weight(1f).height(2.dp).padding(horizontal = 12.dp)) {
                drawLine(c.outlineVariant, Offset.Zero, Offset(size.width, 0f), size.height)
                drawLine(c.tertiary, Offset.Zero, Offset(size.width * progress, 0f), size.height)
            }
            Text(if (current < unlocked && current < count - 1) "Swipe up" else " ", style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
        }
    }
}

@Composable
private fun FeedCard(card: ShopCard, walk: (@Composable () -> Unit)?, onLetterAnswered: (String, Boolean) -> Unit, onSumAnswered: (Boolean) -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val number = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "lnum, tnum")
    YogaCard {
        when (card) {
            is ShopCard.Today -> {
                YogaEyebrow("Today so far")
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    YogaStat("${card.blocked}", "blocked")
                    YogaStat("${card.laters}", "later")
                    YogaStat("${(card.laters - card.cameBack).coerceAtLeast(0)}", "stayed away")
                }
                card.chapter?.let { Text("Tonight's chapter: $it", style = MaterialTheme.typography.bodyMedium, color = muted, modifier = Modifier.padding(top = 12.dp)) }
            }
            is ShopCard.Letter -> {
                var picked by rememberSaveable(card.glyph) { mutableStateOf<String?>(null) }
                YogaEyebrow(card.scriptLabel)
                Text(card.glyph, style = MaterialTheme.typography.displayLarge, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp))
                Text(when (picked) { null -> "How does it sound?"; card.sound -> "Yes, “${card.sound}”."; else -> "It's “${card.sound}”." },
                    style = MaterialTheme.typography.bodyMedium, color = muted)
                CardChips { card.options.forEach { o -> YogaChip(o, picked == o || (picked != null && o == card.sound), {
                    if (picked == null) { picked = o; onLetterAnswered(card.glyph, o == card.sound) }
                }) } }
            }
            is ShopCard.Sum -> {
                var picked by rememberSaveable(card.question) { mutableStateOf<Int?>(null) }
                YogaEyebrow("A quick sum")
                Text(card.question, style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "lnum, tnum"), modifier = Modifier.padding(vertical = 8.dp))
                Text(when (picked) { null -> "Pick one."; card.answer -> "Right."; else -> "It's ${card.answer}." }, style = MaterialTheme.typography.bodyMedium, color = muted)
                CardChips { card.options.forEach { o -> YogaChip("$o", picked == o || (picked != null && o == card.answer), {
                    if (picked == null) { picked = o; onSumAnswered(o == card.answer) }
                }) } }
            }
            is ShopCard.Story -> {
                YogaEyebrow(card.chapter)
                if (card.lastLine != null) Text("“${card.lastLine}”", style = MaterialTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic),
                    modifier = Modifier.padding(top = 12.dp))
                Text(if (card.revealed >= card.total) "That's tonight's chapter. Read it all this evening."
                    else "Choose Later to read the next line. ${card.revealed} of ${card.total} so far.",
                    style = number.merge(MaterialTheme.typography.bodyMedium), color = muted, modifier = Modifier.padding(top = 12.dp))
            }
            is ShopCard.Note -> {
                YogaEyebrow(card.eyebrow)
                Text(card.text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                if (card.eyebrow == WALK_EYEBROW) walk?.let { Spacer(Modifier.height(8.dp)); it() }
            }
        }
    }
}

const val WALK_EYEBROW = "Walk to earn it"

/** Chips inside a card: the card already has its margins. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CardChips(content: @Composable () -> Unit) = FlowRow(Modifier.fillMaxWidth().padding(top = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }

@Composable
private fun rememberResumed(): Boolean {
    val owner = LocalLifecycleOwner.current
    var resumed by remember { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, _ -> resumed = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return resumed
}
