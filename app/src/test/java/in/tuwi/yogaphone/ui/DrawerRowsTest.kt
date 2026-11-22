package `in`.tuwi.yogaphone.ui

import android.os.UserHandle
import `in`.tuwi.yogaphone.data.AppModel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class DrawerRowsTest {
    private val me = UserHandle.getUserHandleForUid(10_123)
    private val work = UserHandle.getUserHandleForUid(10 * 100_000 + 10_123)
    private val clone = UserHandle.getUserHandleForUid(95 * 100_000 + 10_123)

    private fun app(label: String, user: UserHandle = me, isWork: Boolean = false) =
        AppModel(label, "pkg.$label", "$label.Main", user, isWork = isWork)

    private fun rows(
        query: String = "",
        matches: List<AppModel>,
        work: List<AppModel> = emptyList(),
        groupOf: ((AppModel) -> String)? = null,
        isPaused: (AppModel) -> Boolean = { false },
        showPaused: Boolean = false,
    ) = drawerRows(query, matches, picking = false, isPaused = isPaused, groupOf = groupOf, work = work,
        otherCount = 0, showOthers = false, showPaused = showPaused)

    private fun List<DrawerRow>.assertUniqueKeys() = assertEquals(map { it.key }, map { it.key }.distinct())

    /** Play vitals, version 9: closing the drawer after a search left work apps in the list and in the Work section. */
    @Test fun `stale search matches with work apps do not repeat keys`() {
        val mail = app("Mail")
        val workMail = app("Mail", work, isWork = true)
        val cloneMail = app("Mail", clone, isWork = true)
        val result = rows(query = "", matches = listOf(mail, workMail, cloneMail), work = listOf(workMail, cloneMail))
        result.assertUniqueKeys()
        assertEquals(3, result.count { it is DrawerRow.App })
    }

    @Test fun `a category called Work does not clash with the Work section`() {
        val notes = app("Notes")
        val result = rows(matches = listOf(notes), work = listOf(app("Slack", work, isWork = true)), groupOf = { "Work" })
        result.assertUniqueKeys()
        assertEquals(listOf("Work", "Work"), result.filterIsInstance<DrawerRow.Section>().map { it.title })
    }

    @Test fun `the same app twice in matches shows once`() {
        val a = app("Maps")
        rows(matches = listOf(a, a.copy(isFavorite = true))).also {
            it.assertUniqueKeys()
            assertEquals(1, it.count { row -> row is DrawerRow.App })
        }
    }

    @Test fun `paused apps collapse until opened`() {
        val yt = app("YouTube")
        val list = listOf(app("Clock"), yt)
        assertEquals(1, rows(matches = list, isPaused = { it == yt }).count { it is DrawerRow.App })
        rows(matches = list, isPaused = { it == yt }, showPaused = true).also {
            it.assertUniqueKeys()
            assertEquals(DrawerRow.Kind.PAUSED, (it.last() as DrawerRow.App).kind)
        }
    }

    @Test fun `no matches shows the empty row`() {
        assertEquals(listOf("empty"), rows(query = "zzz", matches = emptyList()).map { it.key })
    }
}
