package `in`.tuwi.yogaphone.shop

import `in`.tuwi.yogaphone.YogaApplication
import `in`.tuwi.yogaphone.guard.GuardDaily
import `in`.tuwi.yogaphone.guard.GuardSurface
import `in`.tuwi.yogaphone.guard.family
import `in`.tuwi.yogaphone.later.LaterDay
import `in`.tuwi.yogaphone.learn.LearnSettings
import `in`.tuwi.yogaphone.learn.LetterDeck
import `in`.tuwi.yogaphone.learn.MathPuzzles
import `in`.tuwi.yogaphone.resist.ResistanceLadder
import `in`.tuwi.yogaphone.story.StoryState
import `in`.tuwi.yogaphone.ui.shop.ShopCard
import `in`.tuwi.yogaphone.ui.shop.WALK_EYEBROW
import java.time.LocalDate
import java.time.LocalTime
import `in`.tuwi.yogaphone.weather.UrgeForecast
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Everything the night shop shows for one blocked moment, read once when the screen opens. */
class ShopSession(
    val cards: List<ShopCard>,
    val dwells: List<Int>,
    val choices: List<Int>,
    val preselected: Int,
    val costLine: String,
    val reasons: List<String>,
    private var deck: LetterDeck?,
) {
    fun answerLetter(app: YogaApplication, scope: CoroutineScope, glyph: String, correct: Boolean) {
        val next = deck?.answer(glyph, correct) ?: return
        deck = next
        scope.launch { app.learnPrefs.saveDeck(next) }
    }
}

suspend fun loadShop(app: YogaApplication, surface: GuardSurface): ShopSession {
    val today = LocalDate.now().toString()
    val daily = app.guardPrefs.daily.first().takeIf { it.date == today } ?: GuardDaily(today)
    val prefs = app.guardPrefs.preferences.first()
    val passes = surface.family().sumOf { daily.passes[it] ?: 0 }
    val wait = ResistanceLadder.waitSeconds(ResistanceLadder.SHORTS_BASE_SECONDS, passes, ResistanceLadder.SHORTS_CAP_SECONDS)
    val dwells = FeedPlan.dwells(wait)
    val later = app.laterLedger.today.first()
    val story = runCatching { app.storyRepository.state.first() }.getOrNull()
    val learn = app.learnPrefs.settings.first()
    val walk = app.walkRepository.isAvailable && prefs.walkEnabled && !prefs.walkPermissionDenied
    val choices = ResistanceLadder.choices(passes)
    val blocked = surface.family().sumOf { daily.blocks[it] ?: 0 }
    val storm = runCatching {
        UrgeForecast.stormNow(UrgeForecast.forecast(app.urgeLog.history.first(), LocalDate.now()).storms, LocalTime.now())
    }.getOrNull()
    val plan = app.weatherPrefs.planToday.first()
    return ShopSession(
        cards = ShopCards.build(dwells.size, blocked, later, story, learn, walk, Random(System.nanoTime()),
            storm?.let { s -> plan?.let { "The ${UrgeForecast.label(s.hour)} storm" to "You saw this one coming. Your plan: ${it.replaceFirstChar { c -> c.lowercase() }}." } }),
        dwells = dwells,
        choices = choices,
        preselected = ResistanceLadder.preselect(prefs.lastPassMinutes, choices),
        costLine = "${ResistanceLadder.ordinal(passes + 1)} time today · ${dwells.size} cards to read",
        reasons = app.shopPrefs.recentReasons.first(),
        deck = learn.deck,
    )
}

object ShopCards {
    /** Small things to notice when there is nothing to learn. Never about willpower. */
    val NOTES = listOf(
        "Look up" to "Find the farthest thing you can see from where you are.",
        "Shoulders" to "Drop your shoulders. They were up near your ears.",
        "Water" to "When did you last drink some water?",
        "Someone" to "Who would be happy to hear from you today?",
        "Breathe" to "In for four. Out for six. Once more.",
        "Outside" to "What is the sky doing right now?",
        "Hands" to "Stretch your fingers wide, then make a loose fist.",
        "Sound" to "Name three sounds you can hear.",
    )

    /**
     * [count] cards: today first, then the story, then letters and sums in turn (when on),
     * the walk card once (when available), and notes for the rest.
     */
    fun build(count: Int, blocked: Int, later: LaterDay, story: StoryState?, learn: LearnSettings, walk: Boolean, random: Random,
              stormPlan: Pair<String, String>? = null): List<ShopCard> {
        val cards = mutableListOf<ShopCard>(ShopCard.Today(blocked, later.count, later.cameBack, story?.chapter?.title))
        stormPlan?.let { (eyebrow, text) -> cards += ShopCard.Note(eyebrow, text) }
        story?.let { s ->
            val revealed = s.progress.revealed
            cards += ShopCard.Story(s.chapter.title, s.chapter.lines.getOrNull(revealed - 1), revealed, s.chapter.lines.size)
        }
        val deck = learn.deck?.takeIf { learn.script != null }
        var walkShown = !walk
        var turn = 0
        var lastGlyph: String? = null
        val notes = NOTES.shuffled(random).toMutableList()
        while (cards.size < count) {
            val slot = turn++ % 3
            when {
                slot == 0 && deck != null -> {
                    var letter = deck.next(random)
                    repeat(3) { if (letter.glyph == lastGlyph) letter = deck.next(random) }
                    lastGlyph = letter.glyph
                    cards += ShopCard.Letter(learn.script!!.label, letter.glyph, letter.sound, deck.options(letter, random))
                }
                slot == 1 && learn.sums -> {
                    val p = MathPuzzles.generate(MathPuzzles.levelFor(learn.sumStreak), random)
                    cards += ShopCard.Sum(p.question, p.answer, p.options)
                }
                !walkShown -> { walkShown = true; cards += ShopCard.Note(WALK_EYEBROW, "Steps you've walked today can pay for this.") }
                else -> {
                    if (notes.isEmpty()) notes += NOTES.shuffled(random)
                    val (eyebrow, text) = notes.removeAt(0)
                    cards += ShopCard.Note(eyebrow, text)
                }
            }
        }
        return cards.take(count)
    }
}
