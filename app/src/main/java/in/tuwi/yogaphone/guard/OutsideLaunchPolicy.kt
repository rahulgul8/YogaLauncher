package `in`.tuwi.yogaphone.guard

/** Pure decision for whether an app opened outside Yoga should be sent through the normal launch gate. */
object OutsideLaunchPolicy {
    const val YOGA_LAUNCH_GRACE_MS = 3_000L
    const val GATE_COOLDOWN_MS = 10_000L

    private val phoneAndEmergencyPackages = setOf(
        "com.android.dialer",
        "com.android.emergency",
        "com.android.phone",
        "com.android.server.telecom",
        "com.google.android.dialer",
        "com.google.android.emergency",
    )

    fun shouldGate(
        pkg: String,
        now: Long,
        ownPkg: String,
        homePackages: Set<String>,
        keyboards: Set<String>,
        isDistractingOrFocusPaused: Boolean,
        delayEnabled: Boolean,
        delayOptOut: Boolean,
        hasPausePass: Boolean,
        urgentLive: Boolean,
        breakFrees: Boolean,
        lastYogaLaunchAt: Long?,
        lastGateAt: Long?,
    ): Boolean {
        if (pkg.isBlank() || pkg == ownPkg || pkg == "android" || pkg == "com.android.systemui") return false
        if (pkg in homePackages || pkg in keyboards || isPhoneOrEmergency(pkg)) return false
        if (!isDistractingOrFocusPaused || !delayEnabled || delayOptOut) return false
        if (hasPausePass || urgentLive || breakFrees) return false
        if (lastYogaLaunchAt != null && now - lastYogaLaunchAt < YOGA_LAUNCH_GRACE_MS) return false
        if (lastGateAt != null && now - lastGateAt < GATE_COOLDOWN_MS) return false
        return true
    }

    private fun isPhoneOrEmergency(pkg: String): Boolean =
        pkg in phoneAndEmergencyPackages ||
            pkg.contains("dialer", ignoreCase = true) ||
            pkg.contains("emergency", ignoreCase = true) ||
            pkg.contains("incall", ignoreCase = true)
}

/** Process-local launch and gate timestamps; entries naturally disappear when Yoga's process restarts. */
object LaunchLedger {
    private val yogaLaunches = mutableMapOf<String, Long>()
    private val gates = mutableMapOf<String, Long>()

    @Synchronized fun recordYogaLaunch(pkg: String, now: Long = System.currentTimeMillis()) {
        yogaLaunches[pkg] = now
    }

    @Synchronized fun recordGate(pkg: String, now: Long = System.currentTimeMillis()) {
        gates[pkg] = now
    }

    @Synchronized fun lastYogaLaunchAt(pkg: String): Long? = yogaLaunches[pkg]
    @Synchronized fun lastGateAt(pkg: String): Long? = gates[pkg]

    @Synchronized internal fun clear() {
        yogaLaunches.clear()
        gates.clear()
    }
}
