package `in`.tuwi.yogaphone.usage

/** The day's moments for Usage → Insights (N7): how often each app was opened, the longest stretch, the first look. */
data class UsageMoments(
    /** Opens per package: each time the app came to the front from another app, home or a dark screen. */
    val opens: Map<String, Int>,
    val longest: Stretch?,
    /** Epoch millis of the first unlock (or first screen-on where keyguard events are missing); null if none. */
    val firstPickupAt: Long?,
    val pickups: Int,
) {
    data class Stretch(val packageName: String, val startAt: Long, val millis: Long)

    /** Average minutes between pickups across the span from the first pickup to [until]; null when it can't be said. */
    fun minutesBetweenPickups(until: Long): Long? {
        val first = firstPickupAt ?: return null
        if (pickups < 2 || until <= first) return null
        return (until - first) / 60_000 / pickups
    }

    companion object {
        /**
         * One pass over the day's events in time order. A stretch ends when another app (home included) comes to the
         * front, or the screen goes off or locks. Activity changes inside one app don't end it. Only events between
         * [start] and [end] count; [excluded] apps (home, Yoga, System UI) end stretches but never get opens.
         */
        fun from(events: List<ForegroundEvent>, start: Long, end: Long, excluded: Set<String>, now: Long = end): UsageMoments {
            val opens = mutableMapOf<String, Int>()
            var current: String? = null
            var since = 0L
            var longest: Stretch? = null
            var firstUnlock: Long? = null
            var firstScreenOn: Long? = null
            var unlocks = 0
            var screenOns = 0
            fun close(at: Long) {
                val pkg = current ?: return
                val from = maxOf(since, start)
                val to = minOf(at, end)
                if (pkg !in excluded && pkg.isNotBlank() && to > from && (longest?.millis ?: 0) < to - from) longest = Stretch(pkg, from, to - from)
                current = null
            }
            for (e in events.sortedBy { it.timestamp }) {
                if (e.timestamp >= end) break
                val inDay = e.timestamp >= start
                when (e.type) {
                    ForegroundEvent.Type.RESUMED -> if (e.packageName != current) {
                        close(e.timestamp)
                        current = e.packageName
                        since = e.timestamp
                        if (inDay && e.packageName.isNotBlank() && e.packageName !in excluded) opens[e.packageName] = (opens[e.packageName] ?: 0) + 1
                    }
                    ForegroundEvent.Type.SCREEN_OFF, ForegroundEvent.Type.LOCKED, ForegroundEvent.Type.SHUTDOWN -> close(e.timestamp)
                    ForegroundEvent.Type.UNLOCKED -> if (inDay) { unlocks++; if (firstUnlock == null) firstUnlock = e.timestamp }
                    ForegroundEvent.Type.SCREEN_ON -> if (inDay) { screenOns++; if (firstScreenOn == null) firstScreenOn = e.timestamp }
                    else -> Unit
                }
            }
            close(minOf(now, end))
            return UsageMoments(opens, longest, firstUnlock ?: firstScreenOn, if (unlocks > 0) unlocks else screenOns)
        }

        /**
         * The 3-hour window holding the most of the day's distracting minutes ([hours] is 24 values), and its share of
         * the day. Null when there's under 20 minutes in total, too little to call any time "hardest".
         */
        fun hardestWindow(hours: List<Long>): Pair<Int, Int>? {
            val total = hours.sum()
            if (hours.size != 24 || total < 20) return null
            val best = (0..21).maxBy { h -> hours[h] + hours[h + 1] + hours[h + 2] }
            val share = ((hours[best] + hours[best + 1] + hours[best + 2]) * 100 / total).toInt()
            return best to share
        }
    }
}
