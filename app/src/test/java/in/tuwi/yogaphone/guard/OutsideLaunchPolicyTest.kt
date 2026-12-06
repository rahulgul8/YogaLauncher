package `in`.tuwi.yogaphone.guard

import `in`.tuwi.yogaphone.focus.PausePassGate
import `in`.tuwi.yogaphone.usage.UrgentWindow
import `in`.tuwi.yogaphone.usage.UrgentWindowPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OutsideLaunchPolicyTest {
    private val pkg = "com.example.distracting"

    private fun shouldGate(
        candidate: String = pkg,
        now: Long = 20_000L,
        ownPkg: String = "in.tuwi.yogaphone",
        homes: Set<String> = emptySet(),
        keyboards: Set<String> = emptySet(),
        eligible: Boolean = true,
        delayEnabled: Boolean = true,
        delayOptOut: Boolean = false,
        hasPausePass: Boolean = false,
        urgentLive: Boolean = false,
        breakFrees: Boolean = false,
        lastYogaLaunchAt: Long? = null,
        lastGateAt: Long? = null,
    ) = OutsideLaunchPolicy.shouldGate(
        candidate, now, ownPkg, homes, keyboards, eligible, delayEnabled, delayOptOut,
        hasPausePass, urgentLive, breakFrees, lastYogaLaunchAt, lastGateAt,
    )

    @Test fun eligibleOutsideLaunchGates() = assertTrue(shouldGate())

    @Test fun ownLauncherKeyboardAndSystemPackagesNeverGate() {
        assertFalse(shouldGate(candidate = "in.tuwi.yogaphone"))
        assertFalse(shouldGate(candidate = "com.example.home", homes = setOf("com.example.home")))
        assertFalse(shouldGate(candidate = "com.example.keyboard", keyboards = setOf("com.example.keyboard")))
        assertFalse(shouldGate(candidate = "com.android.systemui"))
        assertFalse(shouldGate(candidate = "android"))
    }

    @Test fun phoneDialerInCallAndEmergencyPackagesNeverGate() {
        assertFalse(shouldGate(candidate = "com.android.phone"))
        assertFalse(shouldGate(candidate = "com.vendor.dialer"))
        assertFalse(shouldGate(candidate = "com.vendor.incallui"))
        assertFalse(shouldGate(candidate = "com.vendor.emergency.app"))
    }

    @Test fun nonDistractingDisabledAndOptedOutAppsDoNotGate() {
        assertFalse(shouldGate(eligible = false))
        assertFalse(shouldGate(delayEnabled = false))
        assertFalse(shouldGate(delayOptOut = true))
    }

    @Test fun breakPassAndLiveUrgentWindowDoNotGate() {
        assertFalse(shouldGate(breakFrees = true))
        assertFalse(shouldGate(hasPausePass = true))
        assertFalse(shouldGate(urgentLive = true))
    }

    @Test fun expiredPassAndUrgentWindowGateAtTheirExactBoundary() {
        val until = 50_000L
        assertFalse(shouldGate(now = until - 1, hasPausePass = PausePassGate.isActive(until, until - 1)))
        assertTrue(shouldGate(now = until, hasPausePass = PausePassGate.isActive(until, until)))
        val urgent = UrgentWindow(pkg, until)
        assertFalse(shouldGate(now = until - 1, urgentLive = UrgentWindowPolicy.isLive(urgent, until - 1)))
        assertTrue(shouldGate(now = until, urgentLive = UrgentWindowPolicy.isLive(urgent, until)))
    }

    @Test fun yogaLaunchGraceEndsAtExactThreeSecondBoundary() {
        assertFalse(shouldGate(now = 12_999L, lastYogaLaunchAt = 10_000L))
        assertTrue(shouldGate(now = 13_000L, lastYogaLaunchAt = 10_000L))
    }

    @Test fun gateCooldownEndsAtExactTenSecondBoundary() {
        assertFalse(shouldGate(now = 19_999L, lastGateAt = 10_000L))
        assertTrue(shouldGate(now = 20_000L, lastGateAt = 10_000L))
    }

    @Test fun futureTimestampsAreConservativeAndDoNotGate() {
        assertFalse(shouldGate(now = 9_999L, lastYogaLaunchAt = 10_000L))
        assertFalse(shouldGate(now = 9_999L, lastGateAt = 10_000L))
    }

    @Test fun launchLedgerKeepsIndependentLaunchAndGateTimes() {
        LaunchLedger.clear()
        assertNull(LaunchLedger.lastYogaLaunchAt(pkg))
        assertNull(LaunchLedger.lastGateAt(pkg))
        LaunchLedger.recordYogaLaunch(pkg, 100L)
        LaunchLedger.recordGate(pkg, 200L)
        assertTrue(LaunchLedger.lastYogaLaunchAt(pkg) == 100L)
        assertTrue(LaunchLedger.lastGateAt(pkg) == 200L)
        LaunchLedger.clear()
    }
}
