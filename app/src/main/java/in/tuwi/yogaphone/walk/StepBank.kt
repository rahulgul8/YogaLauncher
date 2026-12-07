package `in`.tuwi.yogaphone.walk

data class StepRate(val stepsPerBlock: Int = 500, val minutesPerBlock: Int = 10) {
    init {
        require(stepsPerBlock > 0)
        require(minutesPerBlock > 0)
    }
}

data class StepProgress(val fraction: Float, val stepsNeeded: Long)

/** One local day's step-counter state. Sensor values are cumulative since boot. */
data class StepBank(
    val date: String = "",
    val baseline: Long = 0,
    val last: Long = 0,
    val carried: Long = 0,
    val spentMinutes: Int = 0,
    val lastSampleAtMillis: Long = 0,
) {
    val stepsToday: Long get() = (carried + (last - baseline).coerceAtLeast(0)).coerceAtLeast(0)

    fun sample(counter: Long, date: String, sampledAtMillis: Long = System.currentTimeMillis()): StepBank {
        require(counter >= 0)
        if (this.date != date || this.date.isEmpty()) {
            return StepBank(date, counter, counter, lastSampleAtMillis = sampledAtMillis)
        }
        if (counter < last) {
            return copy(
                baseline = counter,
                last = counter,
                carried = stepsToday,
                lastSampleAtMillis = sampledAtMillis,
            )
        }
        val delta = counter - last
        val elapsed = sampledAtMillis - lastSampleAtMillis
        if (delta > MAX_PLAUSIBLE_JUMP && lastSampleAtMillis > 0 && elapsed < JUMP_WINDOW_MILLIS) {
            // Re-baseline after a bad event so the same impossible jump is not reconsidered forever.
            return copy(
                baseline = counter,
                last = counter,
                carried = stepsToday,
                lastSampleAtMillis = sampledAtMillis,
            )
        }
        return copy(last = counter, lastSampleAtMillis = sampledAtMillis)
    }

    fun earnedMinutes(rate: StepRate = StepRate()): Int =
        ((stepsToday / rate.stepsPerBlock) * rate.minutesPerBlock).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

    fun balance(rate: StepRate = StepRate(), dailyCapMinutes: Int? = null): Int =
        (minOf(earnedMinutes(rate), dailyCapMinutes ?: Int.MAX_VALUE) - spentMinutes).coerceAtLeast(0)

    /** Returns null when there are not enough earned minutes. */
    fun spend(minutes: Int, rate: StepRate = StepRate(), dailyCapMinutes: Int? = null): StepBank? {
        require(minutes > 0)
        return if (balance(rate, dailyCapMinutes) < minutes) null else copy(spentMinutes = spentMinutes + minutes)
    }

    fun progressToNext(rate: StepRate = StepRate()): StepProgress {
        if (balance(rate) >= rate.minutesPerBlock) return StepProgress(1f, 0)
        val intoBlock = stepsToday % rate.stepsPerBlock
        return StepProgress(intoBlock.toFloat() / rate.stepsPerBlock, rate.stepsPerBlock - intoBlock)
    }

    companion object {
        const val MAX_PLAUSIBLE_JUMP = 15_000L
        const val JUMP_WINDOW_MILLIS = 10 * 60_000L
    }
}

data class WalkHistoryEntry(
    val date: String,
    val steps: Long,
    val earnedMinutes: Int,
    val spentMinutes: Int,
)
