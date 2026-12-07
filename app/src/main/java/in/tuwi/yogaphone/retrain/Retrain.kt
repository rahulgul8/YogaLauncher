package `in`.tuwi.yogaphone.retrain

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import `in`.tuwi.yogaphone.guard.GuardSurface
import java.io.IOException
import java.net.URLEncoder
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.retrainStore by preferencesDataStore("retrain")

data class RetrainLink(val url: String, val packageName: String)

/** The retrain experiment (docs/plans/retrain-spike.md): the way through opens on a chosen topic. */
object RetrainLinks {
    fun forSurface(surface: GuardSurface, topic: String?): RetrainLink? {
        val clean = topic?.trim().orEmpty()
        if (clean.isEmpty()) return null
        return when (surface) {
            GuardSurface.YOUTUBE, GuardSurface.BROWSER_YOUTUBE -> RetrainLink(
                "https://www.youtube.com/results?search_query=" + URLEncoder.encode("$clean shorts", "UTF-8"), "com.google.android.youtube")
            GuardSurface.INSTAGRAM, GuardSurface.BROWSER_INSTAGRAM -> {
                val tag = clean.lowercase().filter { it.isLetterOrDigit() }
                if (tag.isEmpty()) null else RetrainLink("https://www.instagram.com/explore/tags/$tag/", "com.instagram.android")
            }
            else -> null
        }
    }
}

class RetrainPrefs(private val context: Context) {
    private val topicKey = stringPreferencesKey("topic")
    private val launchesKey = stringPreferencesKey("launches")
    private val data = context.retrainStore.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    val topic: Flow<String?> = data.map { it[topicKey] }
    val launchesToday: Flow<Int> = data.map { p ->
        p[launchesKey]?.split('|')?.takeIf { it.size == 2 && it[0] == LocalDate.now().toString() }?.get(1)?.toIntOrNull() ?: 0
    }

    suspend fun setTopic(topic: String?) {
        context.retrainStore.edit { if (topic.isNullOrBlank()) it.remove(topicKey) else it[topicKey] = topic.trim() }
    }

    suspend fun recordLaunch() {
        context.retrainStore.edit { p ->
            val today = LocalDate.now().toString()
            val count = p[launchesKey]?.split('|')?.takeIf { it.size == 2 && it[0] == today }?.get(1)?.toIntOrNull() ?: 0
            p[launchesKey] = "$today|${count + 1}"
        }
    }
}

object RetrainLauncher {
    fun launch(context: Context, link: RetrainLink): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link.url)).setPackage(link.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.resolveActivity(context.packageManager) == null) return false
        return try { context.startActivity(intent); true } catch (_: ActivityNotFoundException) { false } catch (_: SecurityException) { false }
    }
}
