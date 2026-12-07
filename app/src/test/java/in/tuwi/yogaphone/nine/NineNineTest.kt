package `in`.tuwi.yogaphone.nine

import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class NineNineTest {
    private fun unlock(time: String) = ScreenChange(LocalTime.parse(time), unlocked = true)
    private fun off(time: String) = ScreenChange(LocalTime.parse(time), unlocked = false)

    @Test fun phasesTurnAtEightNineOhNineAndNineEighteen() {
        assertEquals(NinePhase.QUIET, NineNine.phase(LocalTime.of(19, 59)))
        assertEquals(NinePhase.INVITE, NineNine.phase(LocalTime.of(20, 0)))
        assertEquals(NinePhase.RUNNING, NineNine.phase(LocalTime.of(21, 9)))
        assertEquals(NinePhase.OVER, NineNine.phase(LocalTime.of(21, 18)))
    }

    @Test fun aPhoneLeftLockedIsKept() {
        assertTrue(NineNine.kept(listOf(unlock("20:40"), off("20:45"))))
        assertTrue(NineNine.kept(listOf(unlock("21:05"), off("21:09:40"))))
        assertTrue(NineNine.kept(listOf(off("20:45"), unlock("21:18"))))
    }

    @Test fun anUnlockOrAPhoneStillInUseIsNot() {
        assertFalse(NineNine.kept(listOf(off("20:45"), unlock("21:12"), off("21:13"))))
        assertFalse(NineNine.kept(listOf(unlock("21:00"))))
        assertFalse(NineNine.kept(listOf(unlock("21:00"), off("21:11"))))
        assertFalse(NineNine.kept(emptyList()))
    }

    @Test fun smallCountsAreNotShownAndCityKeysFitTheEndpointRules() {
        assertNull(NineNine.shown(null))
        assertNull(NineNine.shown(NineNine.MIN_SHOWN - 1))
        assertEquals(NineNine.MIN_SHOWN, NineNine.shown(NineNine.MIN_SHOWN))
        NineNine.cities.forEach { assertTrue(it, NineNine.key(it).matches(Regex("[a-z_]{3,24}"))) }
    }
}
