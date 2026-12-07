package `in`.tuwi.yogaphone.shop

import java.time.LocalTime

/** When tonight's ledger is offered on home (ADR 0021). */
object EveningPolicy {
    val FROM: LocalTime = LocalTime.of(19, 0)

    /**
     * From 19:00 to midnight, once per day (until closed), and only when something happened today:
     * at least one block on today's guard record, or at least one later ticket.
     */
    fun shouldShow(now: LocalTime, today: String, dailyDate: String, blocksToday: Int, latersToday: Int, closedOn: String?): Boolean {
        if (now.isBefore(FROM) || closedOn == today) return false
        val blocks = if (dailyDate == today) blocksToday else 0
        return blocks > 0 || latersToday > 0
    }
}
