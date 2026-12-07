package `in`.tuwi.yogaphone.learn

data class MathPuzzle(val question: String, val answer: Int, val options: List<Int>)

object MathPuzzles {
    private const val MINUS = "\u2212"
    private const val TIMES = "\u00d7"

    /**
     * level 1: a + b with a, b in 11..49.
     * level 2: a - b with a in 30..99, b in 11..(a-1).
     * level 3: a x b with a, b in 2..12, written with '\u00d7'.
     * level 4: a x b + c with a, b in 2..9, c in 1..20.
     * Levels below 1 act as 1, above 4 as 4.
     *
     * question looks like "23 + 48 = ?", "64 \u2212 17 = ?", "7 \u00d7 8 = ?", "6 \u00d7 7 + 5 = ?".
     * options: 3 distinct ints including answer, shuffled; distractors are answer +/- (1, 2, 10) chosen
     * with random, never negative.
     */
    fun generate(level: Int, random: kotlin.random.Random): MathPuzzle {
        val lvl = level.coerceIn(1, 4)
        return when (lvl) {
            1 -> level1(random)
            2 -> level2(random)
            3 -> level3(random)
            else -> level4(random)
        }
    }

    private fun level1(random: kotlin.random.Random): MathPuzzle {
        val a = random.nextInt(11, 50)
        val b = random.nextInt(11, 50)
        return puzzle("$a + $b = ?", a + b, random)
    }

    private fun level2(random: kotlin.random.Random): MathPuzzle {
        val a = random.nextInt(30, 100)
        val b = random.nextInt(11, a)
        return puzzle("$a $MINUS $b = ?", a - b, random)
    }

    private fun level3(random: kotlin.random.Random): MathPuzzle {
        val a = random.nextInt(2, 13)
        val b = random.nextInt(2, 13)
        return puzzle("$a $TIMES $b = ?", a * b, random)
    }

    private fun level4(random: kotlin.random.Random): MathPuzzle {
        val a = random.nextInt(2, 10)
        val b = random.nextInt(2, 10)
        val c = random.nextInt(1, 21)
        return puzzle("$a $TIMES $b + $c = ?", a * b + c, random)
    }

    private fun puzzle(question: String, answer: Int, random: kotlin.random.Random): MathPuzzle =
        MathPuzzle(question, answer, options(answer, random))

    private fun options(answer: Int, random: kotlin.random.Random): List<Int> {
        val deltas = listOf(1, 2, 10)
        val distractors = mutableListOf<Int>()
        while (distractors.size < 2) {
            val delta = deltas.random(random)
            val d = answer + if (random.nextBoolean()) delta else -delta
            if (d >= 0 && d != answer && d !in distractors) {
                distractors.add(d)
            }
        }
        return (distractors + answer).shuffled(random)
    }

    /**
     * Level for a streak of correct answers: 0-2 -> 1, 3-5 -> 2, 6-9 -> 3, 10+ -> 4.
     */
    fun levelFor(streak: Int): Int = when {
        streak <= 2 -> 1
        streak <= 5 -> 2
        streak <= 9 -> 3
        else -> 4
    }
}
