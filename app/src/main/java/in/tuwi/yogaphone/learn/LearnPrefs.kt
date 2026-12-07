package `in`.tuwi.yogaphone.learn

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.learnStore by preferencesDataStore("learn")

data class LearnSettings(val script: LearnScript? = null, val sums: Boolean = true, val deck: LetterDeck? = null, val sumStreak: Int = 0)

/** What the night shop teaches while you wait (ADR 0021). Each script keeps its own deck. */
class LearnPrefs(private val context: Context) {
    private val scriptKey = stringPreferencesKey("script")
    private val sumsKey = booleanPreferencesKey("sums")
    private val streakKey = intPreferencesKey("sum_streak")
    private fun deckKey(script: LearnScript) = stringPreferencesKey("deck_${script.name}")

    val settings: Flow<LearnSettings> = context.learnStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p ->
            val script = p[scriptKey]?.let { name -> LearnScript.entries.firstOrNull { it.name == name } }
            LearnSettings(script, p[sumsKey] ?: true,
                script?.let { DeckCodec.decode(p[deckKey(it)])?.takeIf { d -> d.script == it } ?: LetterDeck(it) },
                p[streakKey] ?: 0)
        }

    suspend fun setScript(script: LearnScript?) { context.learnStore.edit { if (script == null) it.remove(scriptKey) else it[scriptKey] = script.name } }
    suspend fun setSums(on: Boolean) { context.learnStore.edit { it[sumsKey] = on } }
    suspend fun saveDeck(deck: LetterDeck) { context.learnStore.edit { it[deckKey(deck.script)] = DeckCodec.encode(deck) } }
    suspend fun recordSum(correct: Boolean) { context.learnStore.edit { it[streakKey] = if (correct) (it[streakKey] ?: 0) + 1 else 0 } }
}
