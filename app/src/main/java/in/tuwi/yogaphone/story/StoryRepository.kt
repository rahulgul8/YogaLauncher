package `in`.tuwi.yogaphone.story

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.storyStore by preferencesDataStore("story")

data class StoryState(val story: Story, val progress: StoryProgress) {
    val chapter: Chapter get() = story.chapters[progress.chapter.coerceIn(0, story.chapters.lastIndex)]
}

/** The night shop's serial story: one line per "Later", one chapter per day (ADR 0021). */
class StoryRepository(private val context: Context) {
    private val chapterKey = intPreferencesKey("chapter")
    private val revealedKey = intPreferencesKey("revealed")
    private val dateKey = stringPreferencesKey("date")

    val story: Story by lazy { StoryParser.parse(context.assets.open(ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }) }

    private fun read(p: Preferences) = StoryProgress(p[chapterKey] ?: 0, p[revealedKey] ?: 0, p[dateKey] ?: "")

    val state: Flow<StoryState> = context.storyStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p -> StoryState(story, StoryRules.rollTo(read(p), story, LocalDate.now().toString())) }

    suspend fun revealNext(): String? {
        var line: String? = null
        context.storyStore.edit { p ->
            val today = LocalDate.now().toString()
            val (next, revealed) = StoryRules.revealNext(StoryRules.rollTo(read(p), story, today), story, today)
            p[chapterKey] = next.chapter; p[revealedKey] = next.revealed; p[dateKey] = next.date
            line = revealed
        }
        return line
    }

    companion object { const val ASSET = "story/the-night-shop.json" }
}
