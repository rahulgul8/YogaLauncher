package `in`.tuwi.yogaphone.shop

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.shopStore by preferencesDataStore("shop")

/** Night shop settings (ADR 0021): on/off, recent reasons and the evening ledger's closed date. */
class ShopPrefs(private val context: Context) {
    private val enabledKey = booleanPreferencesKey("enabled")
    private val reasonsKey = stringPreferencesKey("recent_reasons")
    private val eveningKey = stringPreferencesKey("evening_closed")
    private val data = context.shopStore.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    val enabled: Flow<Boolean> = data.map { it[enabledKey] ?: true }
    val recentReasons: Flow<List<String>> = data.map { p -> p[reasonsKey]?.split('\n')?.filter { it.isNotBlank() }.orEmpty() }
    val eveningClosed: Flow<String?> = data.map { it[eveningKey] }

    suspend fun setEnabled(on: Boolean) { context.shopStore.edit { it[enabledKey] = on } }

    suspend fun recordReason(reason: String) {
        val clean = reason.trim().take(60)
        if (clean.isEmpty()) return
        context.shopStore.edit { p ->
            val old = p[reasonsKey]?.split('\n')?.filter { it.isNotBlank() }.orEmpty()
            p[reasonsKey] = (listOf(clean) + old.filterNot { it.equals(clean, ignoreCase = true) }).take(3).joinToString("\n")
        }
    }

    suspend fun closeEvening(date: String) { context.shopStore.edit { it[eveningKey] = date } }
}
