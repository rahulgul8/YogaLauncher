package `in`.tuwi.yogaphone.later

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

private val Context.laterStore by preferencesDataStore(name = "later")

/** One day of "Later" tickets. Each ticket is a moment the user chose to wait instead of watching. */
data class LaterDay(
    val date: String,
    val tickets: List<Long> = emptyList(),
    val surfaces: Map<String, Int> = emptyMap(),
    val cameBack: Int = 0,
) {
    val count: Int get() = tickets.size
    val stayedAway: Int get() = (count - cameBack).coerceAtLeast(0)
}

/** Pure rules for the Later ledger, kept separate from storage so they can be tested on the JVM. */
object LaterRules {
    /** New day when date differs (fresh LaterDay(today)). Adds the time and increments surfaces[surface.name]. */
    fun add(day: LaterDay?, today: String, at: Long, surface: `in`.tuwi.yogaphone.guard.GuardSurface): LaterDay {
        val base = if (day == null || day.date != today) LaterDay(today) else day
        return base.copy(
            tickets = base.tickets + at,
            surfaces = base.surfaces + (surface.name to ((base.surfaces[surface.name] ?: 0) + 1)),
        )
    }

    /** Marks one came-back when cameBack < count on today's day; otherwise unchanged. A different date returns LaterDay(today). */
    fun cameBack(day: LaterDay?, today: String): LaterDay {
        if (day == null || day.date != today) return LaterDay(today)
        if (day.cameBack >= day.count) return day
        return day.copy(cameBack = day.cameBack + 1)
    }

    /** "2026-12-07|1765000000000,1765000300000|SHORTS:1,REELS:1|1" */
    fun encode(day: LaterDay): String {
        val tickets = day.tickets.joinToString(",")
        val surfaces = day.surfaces.entries.joinToString(",") { "${it.key}:${it.value}" }
        return "${day.date}|$tickets|$surfaces|${day.cameBack}"
    }

    /** null on blank or malformed. */
    fun decode(text: String?): LaterDay? {
        if (text.isNullOrBlank()) return null
        val parts = text.split("|")
        if (parts.size != 4) return null
        val date = parts[0].trim()
        if (date.isEmpty()) return null
        val tickets = parts[1].split(",").filter { it.isNotBlank() }.map { it.trim().toLongOrNull() ?: return null }
        val surfaces = LinkedHashMap<String, Int>()
        parts[2].split(",").filter { it.isNotBlank() }.forEach { entry ->
            val pair = entry.split(":")
            if (pair.size != 2) return null
            val name = pair[0].trim()
            if (name.isEmpty()) return null
            val count = pair[1].trim().toIntOrNull() ?: return null
            if (count < 0) return null
            surfaces[name] = count
        }
        val cameBack = parts[3].trim().toIntOrNull() ?: return null
        if (cameBack < 0) return null
        return LaterDay(date, tickets, surfaces, cameBack)
    }
}

/** Stores today's "Later" tickets and how many times the user came back anyway. */
class LaterLedger(private val context: Context) {
    private val store = context.applicationContext.laterStore
    private val todayKey = stringPreferencesKey("today")

    /** Today's day (an empty LaterDay(today) when the stored one is from another date). */
    val today: Flow<LaterDay> = store.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            val day = LaterRules.decode(prefs[todayKey])
            val date = currentDate()
            if (day == null || day.date != date) LaterDay(date) else day
        }

    suspend fun add(surface: `in`.tuwi.yogaphone.guard.GuardSurface, at: Long = System.currentTimeMillis()) {
        val date = currentDate()
        store.edit { prefs ->
            val current = LaterRules.decode(prefs[todayKey])
            prefs[todayKey] = LaterRules.encode(LaterRules.add(current, date, at, surface))
        }
    }

    suspend fun cameBack() {
        val date = currentDate()
        store.edit { prefs ->
            val current = LaterRules.decode(prefs[todayKey])
            prefs[todayKey] = LaterRules.encode(LaterRules.cameBack(current, date))
        }
    }

    private fun currentDate(): String = LocalDate.now().toString()
}
