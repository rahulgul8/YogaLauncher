package `in`.tuwi.yogaphone.shop

import `in`.tuwi.yogaphone.guard.GuardSurface
import kotlin.math.roundToInt

data class InvoiceLine(val company: String, val skips: Int, val minutesKept: Int, val adsRefused: Int)
data class Invoice(val lines: List<InvoiceLine>) {
    val minutesKept: Int get() = lines.sumOf { it.minutesKept }
    val adsRefused: Int get() = lines.sumOf { it.adsRefused }
}
object AttentionInvoice {
    const val MINUTES_PER_SKIP = 5
    const val ADS_PER_MINUTE = 0.6

    /** company: YOUTUBE (Shorts) -> "Google", INSTAGRAM (Reels) -> "Meta", WHATSAPP_STATUS -> "Meta";
     *  any other surface is ignored.
     *  skips per company are summed; minutesKept = skips * MINUTES_PER_SKIP; adsRefused = round(minutesKept * ADS_PER_MINUTE) as Int (kotlin.math.roundToInt).
     *  Lines with 0 skips are left out; order: Meta first, then Google. */
    fun of(skips: Map<GuardSurface, Int>): Invoice {
        val byCompany = mutableMapOf<String, Int>()
        skips.forEach { (surface, count) ->
            if (count > 0) {
                companyOf(surface)?.let { company ->
                    byCompany[company] = (byCompany[company] ?: 0) + count
                }
            }
        }
        val lines = listOf("Meta", "Google").mapNotNull { company ->
            val companySkips = byCompany[company] ?: return@mapNotNull null
            val minutes = companySkips * MINUTES_PER_SKIP
            InvoiceLine(company, companySkips, minutes, (minutes * ADS_PER_MINUTE).roundToInt())
        }
        return Invoice(lines)
    }

    private fun companyOf(surface: GuardSurface): String? = when (surface) {
        GuardSurface.YOUTUBE, GuardSurface.BROWSER_YOUTUBE -> "Google"
        GuardSurface.INSTAGRAM, GuardSurface.BROWSER_INSTAGRAM, GuardSurface.WHATSAPP_STATUS -> "Meta"
    }
}
