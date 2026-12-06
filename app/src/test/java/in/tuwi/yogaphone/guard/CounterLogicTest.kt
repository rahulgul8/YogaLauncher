package `in`.tuwi.yogaphone.guard

import org.junit.Assert.*
import org.junit.Test

class CounterLogicTest {

    @Test
    fun speedFactorAtZeroIsOne() {
        assertEquals(1.0f, CounterLogic.speedFactor(0), 0.001f)
    }

    @Test
    fun speedFactorAtThirtyIsHalf() {
        assertEquals(0.5f, CounterLogic.speedFactor(30), 0.001f)
    }

    @Test
    fun speedFactorAtSixtyIsMinimum() {
        assertEquals(0.35f, CounterLogic.speedFactor(60), 0.001f)
    }

    @Test
    fun speedFactorAtHundredStaysAtMinimum() {
        assertEquals(0.35f, CounterLogic.speedFactor(100), 0.001f)
    }

    @Test
    fun milestoneForReturnsNullWhenNoMilestoneReached() {
        assertNull(CounterLogic.milestoneFor(5, 0))
        assertNull(CounterLogic.milestoneFor(9, 0))
    }

    @Test
    fun milestoneForReturnsTenWhenReached() {
        assertEquals(10, CounterLogic.milestoneFor(10, 0))
        assertEquals(10, CounterLogic.milestoneFor(15, 0))
        assertEquals(10, CounterLogic.milestoneFor(24, 0))
    }

    @Test
    fun milestoneForReturnsTwentyFiveWhenReached() {
        assertEquals(25, CounterLogic.milestoneFor(25, 0))
        assertEquals(25, CounterLogic.milestoneFor(30, 0))
        assertEquals(25, CounterLogic.milestoneFor(49, 0))
    }

    @Test
    fun milestoneForReturnsFiftyWhenReached() {
        assertEquals(50, CounterLogic.milestoneFor(50, 0))
        assertEquals(50, CounterLogic.milestoneFor(60, 0))
        assertEquals(50, CounterLogic.milestoneFor(100, 0))
    }

    @Test
    fun milestoneForRespectsLastFiredToday() {
        // 10 already fired today, next is 25
        assertEquals(25, CounterLogic.milestoneFor(30, 10))
        // 10 and 25 fired, next is 50
        assertEquals(50, CounterLogic.milestoneFor(50, 25))
        // All fired, returns null
        assertNull(CounterLogic.milestoneFor(60, 50))
        // Count hasn't reached next milestone
        assertNull(CounterLogic.milestoneFor(20, 10))
        assertNull(CounterLogic.milestoneFor(40, 25))
    }

    @Test
    fun migrateGuardStyleBurningBecomesFireHead() {
        assertEquals(GuardStyle.FIRE_HEAD, CounterLogic.migrateGuardStyle("BURNING"))
        assertEquals(GuardStyle.FIRE_HEAD, CounterLogic.migrateGuardStyle("burning"))
    }

    @Test
    fun migrateGuardStyleGentleBecomesSimple() {
        assertEquals(GuardStyle.SIMPLE, CounterLogic.migrateGuardStyle("GENTLE"))
        assertEquals(GuardStyle.SIMPLE, CounterLogic.migrateGuardStyle("gentle"))
    }

    @Test
    fun migrateGuardStyleValidNewNamesPassThrough() {
        assertEquals(GuardStyle.SIMPLE, CounterLogic.migrateGuardStyle("SIMPLE"))
        assertEquals(GuardStyle.FIRE_HEAD, CounterLogic.migrateGuardStyle("FIRE_HEAD"))
        assertEquals(GuardStyle.MONEY_BURNING, CounterLogic.migrateGuardStyle("MONEY_BURNING"))
        assertEquals(GuardStyle.HEARTBEAT, CounterLogic.migrateGuardStyle("HEARTBEAT"))
        assertEquals(GuardStyle.BRAIN_MELT, CounterLogic.migrateGuardStyle("BRAIN_MELT"))
    }

    @Test
    fun migrateGuardStyleNullOrGarbageDefaultsToFireHead() {
        assertEquals(GuardStyle.FIRE_HEAD, CounterLogic.migrateGuardStyle(null))
        assertEquals(GuardStyle.FIRE_HEAD, CounterLogic.migrateGuardStyle(""))
        assertEquals(GuardStyle.FIRE_HEAD, CounterLogic.migrateGuardStyle("GARBAGE"))
        assertEquals(GuardStyle.FIRE_HEAD, CounterLogic.migrateGuardStyle("UNKNOWN"))
    }

    @Test
    fun shouldPlayReturnsFalseWhenSoundOff() {
        assertFalse(CounterLogic.shouldPlay(CounterSound.OFF, 2, 50))
        assertFalse(CounterLogic.shouldPlay(CounterSound.OFF, 0, 50))
        assertFalse(CounterLogic.shouldPlay(CounterSound.OFF, 1, 50))
    }

    @Test
    fun shouldPlayReturnsFalseWhenRingerSilent() {
        // SILENT = 0
        assertFalse(CounterLogic.shouldPlay(CounterSound.SUBTLE, 0, 50))
        assertFalse(CounterLogic.shouldPlay(CounterSound.FULL, 0, 50))
    }

    @Test
    fun shouldPlayReturnsFalseWhenRingerVibrate() {
        // VIBRATE = 1
        assertFalse(CounterLogic.shouldPlay(CounterSound.SUBTLE, 1, 50))
        assertFalse(CounterLogic.shouldPlay(CounterSound.FULL, 1, 50))
    }

    @Test
    fun shouldPlayReturnsFalseWhenMediaVolumeZero() {
        assertFalse(CounterLogic.shouldPlay(CounterSound.SUBTLE, 2, 0))
        assertFalse(CounterLogic.shouldPlay(CounterSound.FULL, 2, 0))
        assertFalse(CounterLogic.shouldPlay(CounterSound.SUBTLE, 2, -1))
    }

    @Test
    fun shouldPlayReturnsTrueWhenAllowed() {
        // Normal ringer mode (2 = NORMAL), media volume > 0
        assertTrue(CounterLogic.shouldPlay(CounterSound.SUBTLE, 2, 1))
        assertTrue(CounterLogic.shouldPlay(CounterSound.FULL, 2, 50))
        assertTrue(CounterLogic.shouldPlay(CounterSound.SUBTLE, 3, 10)) // ringer mode 3 is also OK
    }

    @Test
    fun shouldPlayMatrix() {
        val sounds = listOf(CounterSound.OFF, CounterSound.SUBTLE, CounterSound.FULL)
        val ringerModes = listOf(0, 1, 2, 3) // SILENT, VIBRATE, NORMAL, etc.
        val volumes = listOf(0, 1, 50)

        sounds.forEach { sound ->
            ringerModes.forEach { ringer ->
                volumes.forEach { vol ->
                    val expected = sound != CounterSound.OFF && ringer != 0 && ringer != 1 && vol > 0
                    assertEquals("sound=$sound ringer=$ringer vol=$vol", expected, CounterLogic.shouldPlay(sound, ringer, vol))
                }
            }
        }
    }
}