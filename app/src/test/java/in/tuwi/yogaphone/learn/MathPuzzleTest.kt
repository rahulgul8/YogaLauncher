package `in`.tuwi.yogaphone.learn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathPuzzleTest {

    private fun numbersOf(question: String): List<Int> =
        "\\d+".toRegex().findAll(question).map { it.value.toInt() }.toList()

    private fun assertAnswer(level: Int, question: String, answer: Int) {
        val nums = numbersOf(question)
        val expected = when (level) {
            1 -> {
                assertEquals(2, nums.size)
                nums[0] + nums[1]
            }
            2 -> {
                assertEquals(2, nums.size)
                nums[0] - nums[1]
            }
            3 -> {
                assertEquals(2, nums.size)
                nums[0] * nums[1]
            }
            4 -> {
                assertEquals(3, nums.size)
                nums[0] * nums[1] + nums[2]
            }
            else -> throw IllegalArgumentException("unexpected level $level")
        }
        assertEquals(expected, answer)
    }

    private fun assertOptions(puzzle: MathPuzzle) {
        val opts = puzzle.options
        assertEquals(3, opts.size)
        assertEquals(3, opts.toSet().size)
        assertTrue(opts.all { it >= 0 })
        assertTrue(puzzle.answer in opts)
        val allowed = setOf(
            puzzle.answer,
            puzzle.answer - 1, puzzle.answer + 1,
            puzzle.answer - 2, puzzle.answer + 2,
            puzzle.answer - 10, puzzle.answer + 10
        )
        assertTrue(opts.all { it in allowed })
    }

    @Test fun generateEveryLevelAndSeed() {
        for (level in 1..4) {
            for (seed in 0 until 200) {
                val random = Random(seed)
                val puzzle = MathPuzzles.generate(level, random)
                assertAnswer(level, puzzle.question, puzzle.answer)
                assertOptions(puzzle)
                // Same seed must produce the same puzzle.
                assertEquals(puzzle, MathPuzzles.generate(level, Random(seed)))
            }
        }
    }

    @Test fun levelZeroAndNineClamp() {
        val seed = 12345L
        assertEquals(MathPuzzles.generate(1, Random(seed)), MathPuzzles.generate(0, Random(seed)))
        assertEquals(MathPuzzles.generate(4, Random(seed)), MathPuzzles.generate(9, Random(seed)))
    }

    @Test fun levelForBoundaries() {
        assertEquals(1, MathPuzzles.levelFor(0))
        assertEquals(1, MathPuzzles.levelFor(1))
        assertEquals(1, MathPuzzles.levelFor(2))
        assertEquals(2, MathPuzzles.levelFor(3))
        assertEquals(2, MathPuzzles.levelFor(5))
        assertEquals(3, MathPuzzles.levelFor(6))
        assertEquals(3, MathPuzzles.levelFor(9))
        assertEquals(4, MathPuzzles.levelFor(10))
        assertEquals(4, MathPuzzles.levelFor(100))
        assertEquals(1, MathPuzzles.levelFor(-7))
    }

    @Test fun questionFormats() {
        val random = Random(7)
        val p1 = MathPuzzles.generate(1, random)
        assertTrue(p1.question.matches(Regex("""\d+ \+ \d+ = \?""")))
        val p2 = MathPuzzles.generate(2, random)
        assertTrue(p2.question.matches(Regex("""\d+ \u2212 \d+ = \?""")))
        val p3 = MathPuzzles.generate(3, random)
        assertTrue(p3.question.matches(Regex("""\d+ \u00d7 \d+ = \?""")))
        val p4 = MathPuzzles.generate(4, random)
        assertTrue(p4.question.matches(Regex("""\d+ \u00d7 \d+ \+ \d+ = \?""")))
    }
}
