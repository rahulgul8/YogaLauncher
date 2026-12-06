package `in`.tuwi.yogaphone.usage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageExclusionsTest {
    @Test
    fun `defaults merge resolved alarms own app and system packages`() {
        val defaults = defaultExclusions(setOf("vendor.clock"), "in.tuwi.yoga")

        assertTrue("vendor.clock" in defaults)
        assertTrue("in.tuwi.yoga" in defaults)
        assertTrue("com.google.android.deskclock" in defaults)
        assertTrue("com.sec.android.app.clockpackage" in defaults)
        assertTrue("com.android.systemui" in defaults)
        assertTrue("android" in defaults)
    }

    @Test
    fun `migration applies once and a removed default stays removed`() {
        val defaults = setOf("clock", "alarm")
        val migrated = applyDefaultExclusions(UsageExclusionState(setOf("user-choice")), defaults)
        assertEquals(setOf("user-choice", "clock", "alarm"), migrated.packages)
        assertTrue(migrated.defaultsApplied)

        val afterUndo = migrated.copy(packages = migrated.packages - "clock")
        val refreshed = applyDefaultExclusions(afterUndo, defaults)
        assertFalse("clock" in refreshed.packages)
        assertEquals(afterUndo, refreshed)
    }
}
