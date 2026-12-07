package `in`.tuwi.yogaphone.weather

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime

private val Context.urgeStore by preferencesDataStore(name = "urges")

/**
 * Per-day hourly counts of blocked urges, stored as short rows so a forecast can read them fast.
 */
object UrgeRows {
    /** How many local days of history are kept. */
    const val KEEP_DAYS = 28L

    private const val HOURS = 24

    /** Row format "YYYY-MM-DD|c0,c1,...,c23" (24 non-negative ints). Adds 1 at [hour] (0..23, else unchanged) for [date], creating the row if missing. Then drops rows older than today.minusDays(KEEP_DAYS - 1) or after today, and malformed rows. */
    fun add(rows: Set<String>, date: LocalDate, hour: Int, today: LocalDate): Set<String> {
        val oldest = today.minusDays(KEEP_DAYS - 1)
        val days = LinkedHashMap<LocalDate, IntArray>()
        for (row in rows) {
            val parsed = parseRow(row) ?: continue
            if (days.containsKey(parsed.first)) continue
            days[parsed.first] = parsed.second
        }
        if (hour in 0 until HOURS) {
            val counts = days.getOrPut(date) { IntArray(HOURS) }
            counts[hour] += 1
        }
        val kept = LinkedHashSet<String>()
        for ((day, counts) in days) {
            if (day.isBefore(oldest) || day.isAfter(today)) continue
            kept += format(day, counts)
        }
        return kept
    }

    /** Malformed rows (bad date, not exactly 24 ints, negative) are ignored. */
    fun parse(rows: Set<String>): Map<LocalDate, IntArray> {
        val days = LinkedHashMap<LocalDate, IntArray>()
        for (row in rows) {
            val parsed = parseRow(row) ?: continue
            if (days.containsKey(parsed.first)) continue
            days[parsed.first] = parsed.second
        }
        return days
    }

    private fun parseRow(row: String): Pair<LocalDate, IntArray>? {
        val parts = row.split('|')
        if (parts.size != 2) return null
        val day = runCatching { LocalDate.parse(parts[0]) }.getOrNull() ?: return null
        val tokens = parts[1].split(',')
        if (tokens.size != HOURS) return null
        val counts = IntArray(HOURS)
        for (i in 0 until HOURS) {
            val value = tokens[i].toIntOrNull() ?: return null
            if (value < 0) return null
            counts[i] = value
        }
        return day to counts
    }

    private fun format(day: LocalDate, counts: IntArray): String =
        day.toString() + "|" + counts.joinToString(",")
}

/**
 * Remembers the local hour of every blocked Shorts/Reels/Status so tomorrow's likely hours can be forecast.
 */
class UrgeLog(private val context: Context) {
    private val rows = stringSetPreferencesKey("rows")

    /** DataStore "urges", stringSetPreferencesKey("rows"). */
    val history: Flow<Map<LocalDate, IntArray>> = context.urgeStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs -> UrgeRows.parse(prefs[rows] ?: emptySet()) }

    /** Records one urge at [at]; the hour of the day is what the forecast learns from. */
    suspend fun record(at: LocalDateTime = LocalDateTime.now()) {
        val day = at.toLocalDate()
        context.urgeStore.edit { prefs ->
            prefs[rows] = UrgeRows.add(prefs[rows] ?: emptySet(), day, at.hour, day)
        }
    }
}
