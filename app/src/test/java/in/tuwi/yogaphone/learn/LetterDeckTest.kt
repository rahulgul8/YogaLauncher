package `in`.tuwi.yogaphone.learn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LetterDeckTest {

    @Test fun tableSizesAreCorrect() {
        assertEquals(46, ScriptLetters.letters(LearnScript.HIRAGANA).size)
        assertEquals(44, ScriptLetters.letters(LearnScript.DEVANAGARI).size)
        assertEquals(24, ScriptLetters.letters(LearnScript.GREEK).size)
    }

    @Test fun glyphsAndSoundsAreUniquePerScript() {
        for (script in LearnScript.values()) {
            val letters = ScriptLetters.letters(script)
            assertEquals(letters.size, letters.map { it.glyph }.toSet().size)
            assertEquals(letters.size, letters.map { it.sound }.toSet().size)
        }
    }

    @Test fun nextOnANewDeckStaysWithinTheFirstThreeLetters() {
        val deck = LetterDeck(LearnScript.HIRAGANA)
        val firstThree = ScriptLetters.letters(LearnScript.HIRAGANA).take(3)
        repeat(20) {
            assertTrue(firstThree.contains(deck.next(Random(1))))
        }
    }

    @Test fun answerMovesUpCapsAtFourAndWrongResetsToZero() {
        val deck = LetterDeck(LearnScript.GREEK)
        val once = deck.answer("α", true)
        assertEquals(1, once.boxOf("α"))
        assertEquals(0, deck.boxOf("α"))
        val twice = once.answer("α", true)
        assertEquals(2, twice.boxOf("α"))
        val four = twice.answer("α", true).answer("α", true)
        assertEquals(4, four.boxOf("α"))
        assertEquals(4, four.answer("α", true).boxOf("α"))
        assertEquals(1, four.learned)
        assertEquals(0, four.answer("α", false).boxOf("α"))
        assertEquals(0, four.answer("α", false).learned)
    }

    @Test fun optionsContainTheRightSoundAndAreDistinct() {
        val deck = LetterDeck(LearnScript.DEVANAGARI)
        val letter = ScriptLetters.letters(LearnScript.DEVANAGARI).first()
        val options = deck.options(letter, Random(7), 3)
        assertEquals(3, options.size)
        assertTrue(options.contains(letter.sound))
        assertEquals(options.size, options.toSet().size)
    }

    @Test fun encodeDecodeRoundTrip() {
        val deck = LetterDeck(LearnScript.HIRAGANA, linkedMapOf("あ" to 2, "か" to 1))
        val text = DeckCodec.encode(deck)
        assertEquals("HIRAGANA|あ:2,か:1", text)
        assertEquals(deck, DeckCodec.decode(text))
        assertEquals("HIRAGANA|", DeckCodec.encode(LetterDeck(LearnScript.HIRAGANA)))
        assertEquals(
            LetterDeck(LearnScript.HIRAGANA),
            DeckCodec.decode(DeckCodec.encode(LetterDeck(LearnScript.HIRAGANA)))
        )
    }

    @Test fun decodeRejectsBadInputAndIgnoresInvalidEntries() {
        assertNull(DeckCodec.decode(null))
        assertNull(DeckCodec.decode(""))
        assertNull(DeckCodec.decode("NOPE|"))
        assertEquals(LetterDeck(LearnScript.GREEK), DeckCodec.decode("GREEK|α:9"))
        assertEquals(LetterDeck(LearnScript.GREEK), DeckCodec.decode("GREEK|あ:2"))
    }
}
