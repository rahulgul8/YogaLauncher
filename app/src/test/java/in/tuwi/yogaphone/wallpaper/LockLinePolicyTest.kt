package `in`.tuwi.yogaphone.wallpaper

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class LockLinePolicyTest {
    private val today = LocalDate.of(2026, 12, 7)
    private fun line(i: String? = null, d: LocalDate? = today, note: String? = null, left: Int? = null, show: Boolean = false) =
        LockLinePolicy.line(today, i, d, note, left, show)

    @Test fun intentionWins() = assertEquals("Write the draft", line("Write the draft", note = "Under your limit"))
    @Test fun staleIntentionFallsBackToNote() = assertEquals("Under your limit", line("Old", d = today.minusDays(1), note = "Under your limit"))
    @Test fun blankIntentionFallsBackToNote() = assertEquals("Under your limit", line("  ", note = "Under your limit"))
    @Test fun dateWhenNothingElse() = assertEquals("Monday 7 December", line())
    @Test fun allowanceOffByDefault() = assertEquals("Monday 7 December", line(left = 42))
    @Test fun allowanceAppendedRoundedDownToFive() = assertEquals("Monday 7 December · 40 min left", line(left = 43, show = true))
    @Test fun allowanceUnknownAddsNothing() = assertEquals("Monday 7 December", line(left = null, show = true))
    @Test fun allowanceReached() = assertEquals("Monday 7 December · limit reached", line(left = 3, show = true))
    @Test fun cleanIntentionTrimsCollapsesAndCaps() {
        assertEquals("a b", LockLinePolicy.cleanIntention("  a   b \n"))
        assertEquals(60, LockLinePolicy.cleanIntention("x".repeat(100)).length)
    }
}
