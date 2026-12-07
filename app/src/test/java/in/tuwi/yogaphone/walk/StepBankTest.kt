package `in`.tuwi.yogaphone.walk

import org.junit.Assert.*
import org.junit.Test

class StepBankTest {
    private val rate = StepRate(500, 10)

    @Test fun `first sample establishes a baseline`() {
        val bank = StepBank().sample(12_000, "2026-12-07", 1_000)
        assertEquals(0, bank.stepsToday)
        assertEquals(12_000, bank.baseline)
    }

    @Test fun `date rollover clears steps and spending`() {
        val bank = StepBank().sample(100, "2026-12-07", 1_000).sample(900, "2026-12-07", 2_000)
            .spend(10, rate)!!.sample(1_200, "2026-12-08", 3_000)
        assertEquals(0, bank.stepsToday)
        assertEquals(0, bank.spentMinutes)
        assertEquals("2026-12-08", bank.date)
    }

    @Test fun `reboot carries steps and rebaselines`() {
        val bank = StepBank().sample(10_000, "2026-12-07", 1_000)
            .sample(10_700, "2026-12-07", 2_000)
            .sample(40, "2026-12-07", 3_000)
            .sample(340, "2026-12-07", 4_000)
        assertEquals(1_000, bank.stepsToday)
        assertEquals(700, bank.carried)
    }

    @Test fun `rate awards only complete blocks`() {
        val bank = StepBank().sample(0, "2026-12-07", 1_000).sample(1_249, "2026-12-07", 700_000)
        assertEquals(20, bank.earnedMinutes(rate))
        assertEquals(0, bank.progressToNext(rate).stepsNeeded)
        val spent = bank.spend(20, rate)!!
        assertEquals(251, spent.progressToNext(rate).stepsNeeded)
    }

    @Test fun `daily cap limits available minutes`() {
        val bank = StepBank().sample(0, "2026-12-07", 1_000).sample(4_000, "2026-12-07", 700_000)
        assertEquals(30, bank.balance(rate, 30))
    }

    @Test fun `spending subtracts from the bank`() {
        val bank = StepBank().sample(0, "2026-12-07", 1_000).sample(1_000, "2026-12-07", 700_000)
            .spend(10, rate)
        assertNotNull(bank)
        assertEquals(10, bank!!.balance(rate))
        assertEquals(10, bank.spentMinutes)
    }

    @Test fun `spend fails when balance is too low`() {
        val bank = StepBank().sample(0, "2026-12-07", 1_000).sample(499, "2026-12-07", 2_000)
        assertNull(bank.spend(10, rate))
    }

    @Test fun `impossible jump inside ten minutes counts as zero`() {
        val bank = StepBank().sample(1_000, "2026-12-07", 1_000)
            .sample(17_001, "2026-12-07", 2_000)
            .sample(17_101, "2026-12-07", 3_000)
        assertEquals(100, bank.stepsToday)
    }

    @Test fun `large jump after ten minutes is accepted`() {
        val bank = StepBank().sample(1_000, "2026-12-07", 1_000)
            .sample(17_001, "2026-12-07", StepBank.JUMP_WINDOW_MILLIS + 1_000)
        assertEquals(16_001, bank.stepsToday)
    }
}
