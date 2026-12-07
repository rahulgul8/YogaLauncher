package `in`.tuwi.yogaphone.analytics

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.ZoneId

private val Context.funnelStore by preferencesDataStore(name = "funnel")

/** Where consented steps would go. None is installed yet, so every step stays on the phone. */
fun interface FunnelSink { suspend fun send(steps: Map<FunnelStep, Int>): Boolean }

/** Fire-and-forget recording; safe to call from UI, services and repositories. */
class FunnelStore(context: Context, private val sink: FunnelSink? = null) {
    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val key = stringPreferencesKey("reached")

    val record: Flow<FunnelRecord> = app.funnelStore.data.map { FunnelRules.decode(it[key]) }

    fun mark(step: FunnelStep) { scope.launch { runCatching { markNow(step) } } }

    /** Marks the retention steps for a session today. Call from home resume and the guard service. */
    fun active() { scope.launch { runCatching { FunnelRules.activeSteps(day()).forEach { markNow(it) } } } }

    private suspend fun markNow(step: FunnelStep) {
        val day = day()
        var changed = false
        app.funnelStore.edit { p ->
            FunnelRules.mark(FunnelRules.decode(p[key]), step, day)?.let { p[key] = FunnelRules.encode(it); changed = true }
        }
        if (changed) flush()
    }

    private suspend fun flush() {
        val target = sink ?: return
        var pending: Map<FunnelStep, Int> = emptyMap()
        app.funnelStore.edit { p -> FunnelRules.decode(p[key]).let { r -> pending = r.reached.filterKeys { it in r.unsent } } }
        if (pending.isEmpty() || !target.send(pending)) return
        app.funnelStore.edit { p -> p[key] = FunnelRules.encode(FunnelRules.acknowledge(FunnelRules.decode(p[key]), pending.keys)) }
    }

    private fun day(): Int {
        val installed = runCatching { app.packageManager.getPackageInfo(app.packageName, 0).firstInstallTime }.getOrDefault(System.currentTimeMillis())
        return FunnelRules.dayIndex(installed, System.currentTimeMillis(), ZoneId.systemDefault())
    }
}
