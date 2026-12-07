package `in`.tuwi.yogaphone.weather

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

private val Context.weatherStore by preferencesDataStore("weather")

/** Weather preferences kept in the DataStore named "weather". */
class WeatherPrefs(private val context: Context) {
    private object Keys {
        val plan = stringPreferencesKey("plan")
        val recentPlans = stringPreferencesKey("recent_plans")
        val morningClosed = stringPreferencesKey("morning_closed")
    }

    private val data: Flow<Preferences> = context.weatherStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }

    /** Today's plan text, or null when no plan is stored for today (`java.time.LocalDate.now()`). */
    val planToday: Flow<String?> = data.map { p ->
        val raw = p[Keys.plan] ?: return@map null
        val parts = raw.split('|', limit = 2)
        if (parts.size == 2 && parts[0] == LocalDate.now().toString()) parts[1] else null
    }.distinctUntilChanged()

    /** Up to 3 most recent non-blank plans, newest first, de-duplicated case-insensitively. */
    val recentPlans: Flow<List<String>> = data.map { p ->
        (p[Keys.recentPlans] ?: "")
            .split('\n')
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }.distinctUntilChanged()

    /** ISO date the morning forecast was last closed, or null. */
    val morningClosed: Flow<String?> = data.map { p -> p[Keys.morningClosed] }.distinctUntilChanged()

    /** Saves today's plan (trimmed, max 60 chars); blank removes it. Also records it in recent plans. */
    suspend fun setPlan(text: String?) {
        val plan = text?.trim().takeIf { it?.isNotBlank() == true }?.take(60)
        context.weatherStore.edit { p ->
            if (plan == null) {
                p.remove(Keys.plan)
            } else {
                p[Keys.plan] = "${LocalDate.now()}|$plan"
                val recent = (p[Keys.recentPlans] ?: "").split('\n').filter { it.isNotBlank() }
                p[Keys.recentPlans] = (listOf(plan) + recent.filter { it.lowercase() != plan.lowercase() })
                    .take(3)
                    .joinToString("\n")
            }
        }
    }

    /** Records the ISO date the morning forecast was last closed. */
    suspend fun closeMorning(date: String) = context.weatherStore.edit { it[Keys.morningClosed] = date }
}
