package `in`.tuwi.yogaphone.guard

/**
 * Pure logic for shorts counter styles, milestones, and sound gating.
 * No Android framework dependencies.
 */
object CounterLogic {

    /**
     * Speed factor based on count. Higher count = faster animation.
     * Returns value between 0.35 and 1.0.
     * At count=0: 1.0 (slowest)
     * At count=30: 0.5
     * At count>=60: 0.35 (fastest, capped)
     */
    fun speedFactor(count: Int): Float = maxOf(0.35f, 1f - count / 60f)

    /**
     * Migrates stored guard style string to new GuardStyle enum.
     * BURNING -> FIRE_HEAD
     * GENTLE -> SIMPLE
     * Valid new names (SIMPLE, FIRE_HEAD, MONEY_BURNING, HEARTBEAT, BRAIN_MELT) pass through
     * Anything else (including null) -> FIRE_HEAD
     */
    fun migrateGuardStyle(stored: String?): GuardStyle = when (stored?.uppercase()) {
        "BURNING" -> GuardStyle.FIRE_HEAD
        "GENTLE" -> GuardStyle.SIMPLE
        "SIMPLE" -> GuardStyle.SIMPLE
        "FIRE_HEAD" -> GuardStyle.FIRE_HEAD
        "MONEY_BURNING" -> GuardStyle.MONEY_BURNING
        "HEARTBEAT" -> GuardStyle.HEARTBEAT
        "BRAIN_MELT" -> GuardStyle.BRAIN_MELT
        else -> GuardStyle.FIRE_HEAD
    }

    /**
     * Returns the highest milestone (10, 25, 50) that [count] has reached
     * and is greater than [lastFiredToday], else null.
     * Each milestone fires once per day; caller stores the milestone with the date.
     */
    fun milestoneFor(count: Int, lastFiredToday: Int): Int? {
        val milestones = listOf(10, 25, 50)
        return milestones
            .filter { it <= count && it > lastFiredToday }
            .maxOrNull()
    }

    /**
     * Determines if sound should play based on sound setting, ringer mode, and media volume.
     * Returns false when:
     * - sound is OFF
     * - ringerMode is SILENT (0) or VIBRATE (1)
     * - mediaVolume <= 0
     * Uses plain ints, no Android calls.
     */
    fun shouldPlay(sound: CounterSound, ringerMode: Int, mediaVolume: Int): Boolean {
        if (sound == CounterSound.OFF) return false
        if (ringerMode == 0 || ringerMode == 1) return false // SILENT or VIBRATE
        if (mediaVolume <= 0) return false
        return true
    }

    val MILESTONES = intArrayOf(10, 25, 50)
}