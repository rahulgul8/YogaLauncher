package `in`.tuwi.yogaphone.wallpaper

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.wallpaperStore by preferencesDataStore("wallpaper")

data class WallpaperState(
    val enabled: Boolean = false,
    /** Draw a line on the lock wallpaper. On by default once Yoga wallpaper is on. */
    val lockLine: Boolean = true,
    /** Append the minutes left in today's allowance. Off by default: it shows habits. */
    val allowanceLeft: Boolean = false,
    val intention: String = "",
    val intentionDate: LocalDate? = null,
    val lastHash: String = "",
) {
    fun intentionToday(today: LocalDate = LocalDate.now()): String? = intention.takeIf { it.isNotBlank() && intentionDate == today }
}

class WallpaperPrefs(private val context: Context) {
    private object Keys {
        val enabled = booleanPreferencesKey("enabled")
        val lockLine = booleanPreferencesKey("lock_line")
        val allowanceLeft = booleanPreferencesKey("allowance_left")
        val intention = stringPreferencesKey("intention")
        val intentionDate = stringPreferencesKey("intention_date")
        val lastHash = stringPreferencesKey("last_hash")
    }

    val state: Flow<WallpaperState> = context.wallpaperStore.data.map { v ->
        WallpaperState(
            enabled = v[Keys.enabled] ?: false,
            lockLine = v[Keys.lockLine] ?: true,
            allowanceLeft = v[Keys.allowanceLeft] ?: false,
            intention = v[Keys.intention].orEmpty(),
            intentionDate = v[Keys.intentionDate]?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            lastHash = v[Keys.lastHash].orEmpty(),
        )
    }

    suspend fun current(): WallpaperState = state.first()
    suspend fun setEnabled(value: Boolean) = context.wallpaperStore.edit { it[Keys.enabled] = value; if (!value) it[Keys.lastHash] = "" }
    suspend fun setLockLine(value: Boolean) = context.wallpaperStore.edit { it[Keys.lockLine] = value }
    suspend fun setAllowanceLeft(value: Boolean) = context.wallpaperStore.edit { it[Keys.allowanceLeft] = value }
    suspend fun setHash(value: String) = context.wallpaperStore.edit { it[Keys.lastHash] = value }
    suspend fun setIntention(text: String, today: LocalDate = LocalDate.now()) = context.wallpaperStore.edit {
        it[Keys.intention] = text; it[Keys.intentionDate] = today.toString()
    }
}
