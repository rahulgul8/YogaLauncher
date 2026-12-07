package `in`.tuwi.yogaphone.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingStepsTest {
    private val full = listOf(Step.MIRROR, Step.BLOCKS, Step.PACE, Step.HOME, Step.PROMISE)

    @Test fun newUserGetsFiveScreens() {
        assertEquals(full, onboardingSteps(0, replay = false))
    }
    @Test fun noBlocksStepWhenGuardCantAct() {
        assertEquals(listOf(Step.MIRROR, Step.PACE, Step.HOME, Step.PROMISE), onboardingSteps(0, replay = false, blocksAvailable = false))
    }
    @Test fun customiseAddsTheDetailedStepsAfterPace() {
        val steps = onboardingSteps(0, replay = false, customise = true)
        assertEquals(listOf(Step.PACE, Step.ALLOWANCE, Step.NUDGES, Step.HOME), steps.subList(2, 6))
    }
    @Test fun earlierWalkthroughsGetOnlyWhatsNew() {
        assertEquals(listOf(Step.BLOCKS, Step.PROMISE), onboardingSteps(3, replay = false))
        assertEquals(listOf(Step.PROMISE), onboardingSteps(2, replay = false, blocksAvailable = false))
    }
    @Test fun replayRestoresFullWalkthrough() {
        assertEquals(full, onboardingSteps(3, replay = true))
    }
    @Test fun allowanceRoundsDownToQuarterHour() {
        assertEquals(90, onboardingAllowancePrefill(120.0, 3))
        assertEquals(105, onboardingAllowancePrefill(140.0, 7))
    }
    @Test fun allowanceClampsAndNeedsThreeDays() {
        assertEquals(30, onboardingAllowancePrefill(10.0, 3))
        assertEquals(240, onboardingAllowancePrefill(1000.0, 7))
        assertEquals(90, onboardingAllowancePrefill(300.0, 2))
    }
    @Test fun pacesTightenInOrder() {
        val gentle = pacePlan(Pace.GENTLE, 200.0, 7)
        val balanced = pacePlan(Pace.BALANCED, 200.0, 7)
        val strong = pacePlan(Pace.STRONG, 200.0, 7)
        assertNull(gentle.allowanceMinutes)
        assertFalse(gentle.blockShorts)
        assertEquals(150, balanced.allowanceMinutes)
        assertEquals(120, strong.allowanceMinutes)
        assertTrue(strong.greyOverLimit && !balanced.greyOverLimit)
    }
    @Test fun strongWithoutHistoryStartsAtAnHour() {
        assertEquals(60, pacePlan(Pace.STRONG, 0.0, 0).allowanceMinutes)
    }
    @Test fun yearView() {
        assertEquals(38, daysPerYear(150.0))
        assertEquals(0, daysPerYear(Double.NaN))
    }
    @Test fun minutesBackRoundsToFive() {
        assertEquals(45, minutesBack(197.0, 150))
        assertNull(minutesBack(152.0, 150))
        assertNull(minutesBack(200.0, null))
    }
    @Test fun breakSlotsAreAtLeastTwoHoursAhead() {
        val zone = java.time.ZoneId.of("Asia/Kolkata")
        val saturday7pm = java.time.ZonedDateTime.of(2026, 11, 28, 19, 0, 0, 0, zone)
        val (start, end) = BreakSlot.SATURDAY_EVENING.next(saturday7pm)
        assertEquals(java.time.ZonedDateTime.of(2026, 12, 5, 20, 0, 0, 0, zone).toInstant().toEpochMilli(), start)
        assertEquals(3 * 3_600_000L, end - start)
        val friday = java.time.ZonedDateTime.of(2026, 11, 27, 9, 0, 0, 0, zone)
        assertEquals(java.time.ZonedDateTime.of(2026, 11, 28, 20, 0, 0, 0, zone).toInstant().toEpochMilli(),
            BreakSlot.SATURDAY_EVENING.next(friday).first)
    }
}
