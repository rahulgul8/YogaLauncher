package `in`.tuwi.yogaphone.insights

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import `in`.tuwi.yogaphone.data.dataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * What the person wants their time back for (onboarding v4, "What for?"), and the pace they chose. Later used by the
 * Instead list (M5) and the morning note. Kept on the phone only.
 */
class TimeFor(private val context: Context) {
    private val goalsKey = stringPreferencesKey("time_for_goals")
    private val paceKey = stringPreferencesKey("onboarding_pace")

    val goals: Flow<List<String>> = context.dataStore.data.map { p -> p[goalsKey].orEmpty().split(SEPARATOR).filter { it.isNotBlank() } }
    val pace: Flow<String?> = context.dataStore.data.map { it[paceKey] }

    suspend fun setGoals(goals: List<String>) = context.dataStore.edit { p ->
        p[goalsKey] = goals.map { it.replace(SEPARATOR, " ").trim() }.filter { it.isNotBlank() }.distinct().take(3).joinToString(SEPARATOR)
    }

    suspend fun setPace(pace: String) = context.dataStore.edit { it[paceKey] = pace }

    companion object {
        private const val SEPARATOR = "\u001F"

        /** "reading and family", "reading, family and sleep": goals as a phrase for the promise card. */
        fun phrase(goals: List<String>): String = when (goals.size) {
            0 -> ""
            1 -> goals[0].lowercase()
            else -> goals.dropLast(1).joinToString(", ") { it.lowercase() } + " and " + goals.last().lowercase()
        }
    }
}
