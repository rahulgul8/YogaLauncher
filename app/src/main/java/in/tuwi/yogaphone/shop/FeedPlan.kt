package `in`.tuwi.yogaphone.shop

/** Splits the resistance-ladder wait into feed cards with a minimum time each (ADR 0021). */
object FeedPlan {
    const val MIN_CARDS = 3
    const val MAX_CARDS = 8
    const val SECONDS_PER_CARD = 5

    /** Seconds per card: as even as possible, larger shares first, summing to the wait. */
    fun dwells(waitSeconds: Int): List<Int> {
        val wait = waitSeconds.coerceAtLeast(0)
        if (wait < MIN_CARDS) return List(MIN_CARDS) { if (it < wait) 1 else 0 }
        val cards = ((wait + SECONDS_PER_CARD - 1) / SECONDS_PER_CARD).coerceIn(MIN_CARDS, MAX_CARDS)
        val base = wait / cards
        val extra = wait % cards
        return List(cards) { if (it < extra) base + 1 else base }
    }
}
