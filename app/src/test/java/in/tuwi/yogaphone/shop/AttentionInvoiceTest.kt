package `in`.tuwi.yogaphone.shop

import `in`.tuwi.yogaphone.guard.GuardSurface
import org.junit.Assert.*
import org.junit.Test

class AttentionInvoiceTest {
    @Test fun reelsAndStatusAreMetaShortsAreGoogle() {
        val invoice = AttentionInvoice.of(mapOf(
            GuardSurface.INSTAGRAM to 3,
            GuardSurface.WHATSAPP_STATUS to 1,
            GuardSurface.YOUTUBE to 2
        ))
        assertEquals(listOf("Meta", "Google"), invoice.lines.map { it.company })
        assertEquals(4, invoice.lines[0].skips)
        assertEquals(20, invoice.lines[0].minutesKept)
        assertEquals(12, invoice.lines[0].adsRefused)
        assertEquals(2, invoice.lines[1].skips)
        assertEquals(10, invoice.lines[1].minutesKept)
        assertEquals(6, invoice.lines[1].adsRefused)
        assertEquals(30, invoice.minutesKept)
        assertEquals(18, invoice.adsRefused)
    }

    @Test fun emptyMapHasNoLines() {
        assertEquals(emptyList<InvoiceLine>(), AttentionInvoice.of(emptyMap()).lines)
    }

    @Test fun zeroCountsAreLeftOut() {
        val invoice = AttentionInvoice.of(mapOf(
            GuardSurface.YOUTUBE to 0,
            GuardSurface.INSTAGRAM to 2,
            GuardSurface.WHATSAPP_STATUS to 0
        ))
        assertEquals(listOf("Meta"), invoice.lines.map { it.company })
        assertEquals(2, invoice.lines[0].skips)
        assertEquals(10, invoice.lines[0].minutesKept)
        assertEquals(6, invoice.lines[0].adsRefused)
        assertEquals(10, invoice.minutesKept)
        assertEquals(6, invoice.adsRefused)
    }

    @Test fun browserSurfacesBillTheSameCompanies() {
        val invoice = AttentionInvoice.of(mapOf(
            GuardSurface.BROWSER_YOUTUBE to 3,
            GuardSurface.BROWSER_INSTAGRAM to 2
        ))
        assertEquals(listOf(InvoiceLine("Meta", 2, 10, 6), InvoiceLine("Google", 3, 15, 9)), invoice.lines)
    }
}
