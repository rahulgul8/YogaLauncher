package `in`.tuwi.yogaphone.focus

import android.content.Context
import `in`.tuwi.yogaphone.YogaApplication
import `in`.tuwi.yogaphone.data.db.PlannedBreakEntity
import `in`.tuwi.yogaphone.data.db.YogaDatabase
import `in`.tuwi.yogaphone.pro.Entitlement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId

fun PlannedBreakEntity.selectedApps(): Set<String>? =
    if (apps == "ALL") null else apps.split(',').filter(String::isNotBlank).toSet()

fun PlannedBreakEntity.frees(packageName: String, distracting: Boolean): Boolean =
    if (apps == "ALL") distracting else packageName in selectedApps().orEmpty()

fun PlannedBreakEntity.isActive(now: Long): Boolean =
    startMillis <= now && now < endMillis && (endedEarlyAt == null || now < endedEarlyAt)

fun PlannedBreakEntity.isCancelledBeforeStart(): Boolean = endedEarlyAt?.let { it <= startMillis } == true

fun PlannedBreakEntity.toWindow() = BreakWindow(id, startMillis, endMillis, selectedApps(), includeShorts, createdAt, endedEarlyAt)

data class BreakDraft(
    val id: Long = 0,
    val name: String,
    val startMillis: Long,
    val endMillis: Long,
    val apps: Set<String>? = null,
    val includeShorts: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

sealed interface SaveBreakResult {
    data class Saved(val id: Long) : SaveBreakResult
    data class Rejected(val validation: BreakValidation) : SaveBreakResult
    data object Missing : SaveBreakResult
}

class BreakRepository(
    private val context: Context,
    database: YogaDatabase,
) {
    private val dao = database.plannedBreakDao()
    private val system = BreakSystem(context)
    private val defaults = context.getSharedPreferences("planned_break_defaults", Context.MODE_PRIVATE)

    val breaks: Flow<List<PlannedBreakEntity>> = dao.observeAll()

    suspend fun all(): List<PlannedBreakEntity> = withContext(Dispatchers.IO) { dao.all() }
    suspend fun activeAtEpoch(now: Long = System.currentTimeMillis()): PlannedBreakEntity? =
        withContext(Dispatchers.IO) { dao.activeAt(now) }

    suspend fun frees(packageName: String, distracting: Boolean, now: Long = System.currentTimeMillis()): Boolean =
        activeAtEpoch(now)?.frees(packageName, distracting) == true

    suspend fun save(draft: BreakDraft): SaveBreakResult = withContext(Dispatchers.IO) {
        val old = draft.id.takeIf { it != 0L }?.let { dao.get(it) }
        if (draft.id != 0L && old == null) return@withContext SaveBreakResult.Missing
        val candidate = PlannedBreakEntity(
            id = draft.id,
            name = draft.name.trim().take(40),
            startMillis = draft.startMillis,
            endMillis = draft.endMillis,
            apps = draft.apps?.sorted()?.joinToString(",") ?: "ALL",
            includeShorts = draft.includeShorts,
            createdAt = old?.createdAt ?: draft.createdAt,
            endedEarlyAt = old?.endedEarlyAt,
        )
        val app = context.applicationContext as YogaApplication
        val pro = app.proRepository.current().entitlement != Entitlement.FREE
        val validation = BreakPolicy.validate(candidate.toWindow(), dao.all().map(PlannedBreakEntity::toWindow), pro)
        if (!validation.allowed) return@withContext SaveBreakResult.Rejected(validation)
        val id = if (candidate.id == 0L) dao.insert(candidate) else { dao.save(candidate); candidate.id }
        defaults.edit()
            .putInt("day", Instant.ofEpochMilli(candidate.startMillis).atZone(ZoneId.systemDefault()).dayOfWeek.value)
            .putInt("start", Instant.ofEpochMilli(candidate.startMillis).atZone(ZoneId.systemDefault()).toLocalTime().toSecondOfDay() / 60)
            .putInt("end", Instant.ofEpochMilli(candidate.endMillis).atZone(ZoneId.systemDefault()).toLocalTime().toSecondOfDay() / 60)
            .apply()
        system.schedule(candidate.copy(id = id))
        SaveBreakResult.Saved(id)
    }

    suspend fun rename(id: Long, name: String) = withContext(Dispatchers.IO) {
        dao.get(id)?.let { dao.save(it.copy(name = name.trim().take(40))) }
    }

    suspend fun endEarly(id: Long, now: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        dao.get(id)?.let {
            dao.save(it.copy(endedEarlyAt = minOf(now, it.endMillis)))
            system.cancel(it)
        }
    }

    suspend fun reconcileNotifications(now: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        dao.all().filter { it.endedEarlyAt == null && it.endMillis - BreakSystem.TEN_MINUTES > now }
            .forEach(system::schedule)
    }

    fun lastDay(): DayOfWeek? = defaults.getInt("day", 0).takeIf { it in 1..7 }?.let(DayOfWeek::of)
    fun lastStartMinute(): Int? = defaults.getInt("start", -1).takeIf { it in 0 until 24 * 60 }
    fun lastEndMinute(): Int? = defaults.getInt("end", -1).takeIf { it in 0 until 24 * 60 }
}
