package `in`.tuwi.yogaphone.nine

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.nineStore by preferencesDataStore("nine")

data class NineSettings(val joined: Boolean = false, val city: String? = null, val reportedDate: String? = null)

/** 9:09 choices on this phone (ADR 0022). Off until joined. */
class NinePrefs(private val context: Context) {
    private val joinedKey = booleanPreferencesKey("joined")
    private val cityKey = stringPreferencesKey("city")
    private val reportedKey = stringPreferencesKey("reported")

    val settings: Flow<NineSettings> = context.nineStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { NineSettings(it[joinedKey] ?: false, it[cityKey], it[reportedKey]) }

    suspend fun join(city: String) { context.nineStore.edit { it[joinedKey] = true; it[cityKey] = city } }
    suspend fun leave() { context.nineStore.edit { it[joinedKey] = false } }
    suspend fun markReported(date: String) { context.nineStore.edit { it[reportedKey] = date } }
}

/** Android 9 and later record unlocks and screen-offs; reading them needs Usage Access. */
object NineScreen {
    val supported = Build.VERSION.SDK_INT >= 28

    suspend fun changes(context: Context, date: LocalDate): List<ScreenChange> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < 28) return@withContext emptyList()
        val zone = ZoneId.systemDefault()
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.atTime(NineNine.END).atZone(zone).toInstant().toEpochMilli()
        runCatching {
            val events = context.getSystemService(UsageStatsManager::class.java).queryEvents(start, end)
            val event = UsageEvents.Event()
            buildList {
                while (events.getNextEvent(event)) {
                    val unlocked = when (event.eventType) {
                        UsageEvents.Event.KEYGUARD_HIDDEN -> true
                        UsageEvents.Event.SCREEN_NON_INTERACTIVE -> false
                        else -> continue
                    }
                    add(ScreenChange(Instant.ofEpochMilli(event.timeStamp).atZone(zone).toLocalTime(), unlocked))
                }
            }
        }.getOrDefault(emptyList())
    }
}
