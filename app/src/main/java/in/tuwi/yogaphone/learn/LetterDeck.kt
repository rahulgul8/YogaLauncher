package `in`.tuwi.yogaphone.learn

import kotlin.random.Random

/**
 * A Leitner deck for one script.
 *
 * Boxes run from 0 to 4; letters that were never answered sit in box 0. A correct
 * answer moves a letter one box up (capped at 4), a wrong answer sends it back to box 0.
 */
data class LetterDeck(val script: LearnScript, val boxes: Map<String, Int> = emptyMap()) {

    /** The box [glyph] is in; unknown glyphs count as box 0. */
    fun boxOf(glyph: String): Int = boxes[glyph] ?: 0

    /**
     * Picks the next letter: among the eligible letters, the ones in the lowest box
     * present are candidates and one of them is chosen with [random].
     *
     * Only the first `introduced + 3` letters of the table are eligible, where
     * `introduced` is the count of glyphs with box >= 1; at least 3 letters are eligible.
     */
    fun next(random: Random): Letter {
        val table = ScriptLetters.letters(script)
        val known = table.map { it.glyph }.toSet()
        val introduced = boxes.count { (glyph, box) -> box >= 1 && glyph in known }
        val eligibleCount = (introduced + 3).coerceAtLeast(3).coerceAtMost(table.size)
        val eligible = table.take(eligibleCount)
        val lowestBox = eligible.minOf { boxOf(it.glyph) }
        val candidates = eligible.filter { boxOf(it.glyph) == lowestBox }
        return candidates[random.nextInt(candidates.size)]
    }

    /** Correct: box + 1 (max 4). Wrong: box 0. Returns a new deck. */
    fun answer(glyph: String, correct: Boolean): LetterDeck {
        val newBox = if (correct) (boxOf(glyph) + 1).coerceAtMost(4) else 0
        return copy(boxes = boxes + (glyph to newBox))
    }

    /**
     * [count] distinct sounds: the letter's own sound plus (count - 1) other sounds from
     * the same script, shuffled with [random]. [count] is clamped to 2..table size.
     */
    fun options(letter: Letter, random: Random, count: Int = 3): List<String> {
        val table = ScriptLetters.letters(script)
        val size = count.coerceIn(2, table.size)
        val others = table.map { it.sound }.filter { it != letter.sound }.shuffled(random)
        return (others.take(size - 1) + letter.sound).shuffled(random)
    }

    /** Number of glyphs that reached box 4. */
    val learned: Int
        get() {
            val known = ScriptLetters.letters(script).map { it.glyph }.toSet()
            return boxes.count { (glyph, box) -> box == 4 && glyph in known }
        }
}

/** Compact text codec for [LetterDeck] instances. */
object DeckCodec {

    /** "HIRAGANA|あ:2,か:1" ; an empty boxes map encodes as "HIRAGANA|". */
    fun encode(deck: LetterDeck): String {
        val body = deck.boxes.entries.joinToString(",") { "${it.key}:${it.value}" }
        return "${deck.script.name}|$body"
    }

    /**
     * Returns null for blank, unknown script or malformed text; entries whose box is not
     * 0..4 or whose glyph is not in the script are ignored.
     */
    fun decode(text: String?): LetterDeck? {
        if (text.isNullOrBlank()) return null
        val raw = text.trim()
        val separator = raw.indexOf('|')
        if (separator <= 0 || raw.indexOf('|', separator + 1) >= 0) return null
        val script = LearnScript.values().firstOrNull { it.name == raw.substring(0, separator) }
            ?: return null
        val known = ScriptLetters.letters(script).map { it.glyph }.toSet()
        val decoded = LinkedHashMap<String, Int>()
        val body = raw.substring(separator + 1)
        if (body.isNotEmpty()) {
            for (entry in body.split(',')) {
                if (entry.isBlank()) continue
                val colon = entry.indexOf(':')
                if (colon < 0) return null
                val glyph = entry.substring(0, colon)
                if (glyph !in known) continue
                val box = entry.substring(colon + 1).toIntOrNull() ?: continue
                if (box !in 0..4) continue
                decoded[glyph] = box
            }
        }
        return LetterDeck(script, decoded)
    }
}
