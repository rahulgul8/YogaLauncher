package `in`.tuwi.yogaphone.guard

import android.content.Context
import androidx.datastore.preferences.core.*
import `in`.tuwi.yogaphone.data.dataStore
import `in`.tuwi.yogaphone.walk.StepBank
import `in`.tuwi.yogaphone.walk.StepRate
import `in`.tuwi.yogaphone.walk.WalkHistoryEntry
import java.time.LocalDate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

/** Only preferences and aggregate daily counters; no app/window content is persisted. */
class GuardPrefs(private val context: Context) {
    private val live = booleanPreferencesKey("guard_live")
    private val style = stringPreferencesKey("guard_style")
    private val sound = stringPreferencesKey("guard_sound")
    private val start = stringPreferencesKey("guard_start")
    private val y = intPreferencesKey("guard_y")
    private val history = stringSetPreferencesKey("guard_blocks_7d")
    private val strict = booleanPreferencesKey("guard_strict")
    private val strictOff = stringPreferencesKey("guard_strict_off_from")
    private val lastPass = intPreferencesKey("guard_last_pass_minutes")
    private val passHistory = stringSetPreferencesKey("guard_passes_7d")
    private val resistHistory = stringSetPreferencesKey("guard_resisted_7d")
    private val walkedHistory = stringSetPreferencesKey("guard_walked_passes_7d")
    private val walkEnabled = booleanPreferencesKey("guard_walk_enabled")
    private val walkSteps = intPreferencesKey("guard_walk_steps_per_block")
    private val walkMinutes = intPreferencesKey("guard_walk_minutes_per_block")
    private val walkCap = intPreferencesKey("guard_walk_daily_cap_minutes")
    private val walkingOnly = booleanPreferencesKey("guard_walking_only")
    private val walkPermissionDenied = booleanPreferencesKey("guard_walk_permission_denied")
    private val walkDate = stringPreferencesKey("guard_walk_date")
    private val walkBaseline = longPreferencesKey("guard_walk_baseline")
    private val walkLast = longPreferencesKey("guard_walk_last")
    private val walkCarried = longPreferencesKey("guard_walk_carried")
    private val walkSpent = intPreferencesKey("guard_walk_spent_minutes")
    private val walkSampleAt = longPreferencesKey("guard_walk_sample_at")
    private val walkHistory = stringSetPreferencesKey("guard_walk_history_7d")
    private fun passUntil(s: GuardSurface) = longPreferencesKey("guard_${s.name}_pass_until")
    private fun passMinutes(s: GuardSurface) = intPreferencesKey("guard_${s.name}_pass_minutes")
    private fun passes(s: GuardSurface) = intPreferencesKey("guard_${s.name}_passes")
    private fun resisted(s: GuardSurface) = intPreferencesKey("guard_${s.name}_resisted")
    private fun walkedPasses(s: GuardSurface) = intPreferencesKey("guard_${s.name}_walked_passes")
    private val day = stringPreferencesKey("guard_day")
    private fun enabled(s: GuardSurface) = booleanPreferencesKey("guard_${s.name}_enabled")
    private fun allowance(s: GuardSurface) = intPreferencesKey("guard_${s.name}_allowance")
    private fun last(s: GuardSurface) = intPreferencesKey("guard_${s.name}_last")
    private fun blocks(s: GuardSurface) = intPreferencesKey("guard_${s.name}_blocks")
    private fun used(s: GuardSurface) = longPreferencesKey("guard_${s.name}_used")
    private fun watched(s: GuardSurface) = intPreferencesKey("guard_${s.name}_watched")
    private fun watchedAt(hour: Int) = intPreferencesKey("guard_watched_hour_$hour")
    // Milestone tracking: date and last fired milestone for today
    private val milestoneDate = stringPreferencesKey("guard_milestone_date")
    private val milestoneLast = intPreferencesKey("guard_milestone_last")

    private fun read(p: Preferences) = GuardPreferences(
        liveIndicator = p[live] ?: false,
        style = CounterLogic.migrateGuardStyle(p[style]),
        sound = runCatching { CounterSound.valueOf(p[sound].orEmpty()) }.getOrDefault(CounterSound.OFF),
        startCounting = runCatching { StartCounting.valueOf(p[start].orEmpty()) }.getOrDefault(StartCounting.FROM_FIRST_MINUTE),
        positionY = p[y] ?: 80,
        surfaces = GuardSurface.entries.associateWith { s -> SurfaceSettings(p[enabled(s)] ?: false,
            p[allowance(s)] ?: 0, p[last(s)] ?: 10) },
        strict = p[strict] ?: false,
        strictOffFrom = p[strictOff],
        passUntil = GuardSurface.entries.associateWith { p[passUntil(it)] ?: 0L },
        lastPassMinutes = p[lastPass],
        passMinutes = GuardSurface.entries.associateWith { p[passMinutes(it)] ?: 0 },
        walkEnabled = p[walkEnabled] ?: true,
        walkStepsPerBlock = p[walkSteps]?.takeIf { it in setOf(250, 500, 1000) } ?: 500,
        walkMinutesPerBlock = p[walkMinutes]?.takeIf { it in setOf(5, 10, 15) } ?: 10,
        walkDailyCapMinutes = p[walkCap]?.takeIf { it in setOf(20, 30, 60) },
        walkingOnly = p[walkingOnly] ?: false,
        walkPermissionDenied = p[walkPermissionDenied] ?: false,
    )
    val preferences = context.dataStore.data.map(::read).distinctUntilChanged()

    private fun readDaily(p: Preferences) = GuardDaily(p[day].orEmpty(),
        GuardSurface.entries.associateWith { p[blocks(it)] ?: 0 },
        GuardSurface.entries.associateWith { p[used(it)] ?: 0L },
        GuardSurface.entries.associateWith { p[passes(it)] ?: 0 },
        GuardSurface.entries.associateWith { p[resisted(it)] ?: 0 },
        GuardSurface.entries.associateWith { p[watched(it)] ?: 0 },
        (0..23).associateWith { p[watchedAt(it)] ?: 0 },
        GuardSurface.entries.associateWith { p[walkedPasses(it)] ?: 0 })
    val daily = context.dataStore.data.map(::readDaily)

    suspend fun update(transform: (GuardPreferences) -> GuardPreferences) {
        context.dataStore.edit { p ->
            val next = transform(read(p))
            p[live] = next.liveIndicator
            p[style] = next.style.name
            p[sound] = next.sound.name
            p[start] = next.startCounting.name
            p[y] = next.positionY
            p[strict] = next.strict
            p[walkEnabled] = next.walkEnabled
            p[walkSteps] = next.walkStepsPerBlock
            p[walkMinutes] = next.walkMinutesPerBlock
            next.walkDailyCapMinutes?.let { p[walkCap] = it } ?: p.remove(walkCap)
            p[walkingOnly] = next.walkingOnly
            p[walkPermissionDenied] = next.walkPermissionDenied
            next.strictOffFrom?.let { p[strictOff] = it } ?: p.remove(strictOff)
            next.lastPassMinutes?.let { p[lastPass] = it } ?: p.remove(lastPass)
            GuardSurface.entries.forEach { s ->
                p[passUntil(s)] = next.passUntil[s] ?: 0L
                p[passMinutes(s)] = next.passMinutes[s] ?: 0
                val config = next.surface(s)
                p[enabled(s)] = config.enabled
                p[allowance(s)] = config.allowanceMinutes.takeIf { it in setOf(5, 10, 15, 30) } ?: 0
                p[last(s)] = config.lastAllowanceMinutes.takeIf { it in setOf(5, 10, 15, 30) } ?: 10
            }
        }
    }

    /** Date-keyed ring; seven daily aggregate rows, never screen content. */
    val weeklyBlocks = context.dataStore.data.map { p ->
        p[history].orEmpty().mapNotNull { row ->
            val parts = row.split('|')
            val date = runCatching { LocalDate.parse(parts[0]) }.getOrNull() ?: return@mapNotNull null
            date to GuardSurface.entries.associateWith { parts.getOrNull(it.ordinal + 1)?.toIntOrNull() ?: 0 }
        }.toMap()
    }

    private fun writeDaily(p: MutablePreferences, value: GuardDaily, today: LocalDate) {
        val previous = readDaily(p)
        p[history] = guardBlockHistory(p[history].orEmpty(), previous, value, today)
        p[passHistory] = guardBlockHistory(p[passHistory].orEmpty(), previous.copy(blocks = previous.passes), value.copy(blocks = value.passes), today)
        p[resistHistory] = guardBlockHistory(p[resistHistory].orEmpty(), previous.copy(blocks = previous.resisted), value.copy(blocks = value.resisted), today)
        p[walkedHistory] = guardBlockHistory(p[walkedHistory].orEmpty(), previous.copy(blocks = previous.walkedPasses), value.copy(blocks = value.walkedPasses), today)
        p[day] = value.date
        GuardSurface.entries.forEach { s ->
            p[blocks(s)] = value.blocks[s] ?: 0; p[used(s)] = value.usedMillis[s] ?: 0L
            p[passes(s)] = value.passes[s] ?: 0; p[resisted(s)] = value.resisted[s] ?: 0
            p[watched(s)] = value.watched[s] ?: 0
            p[walkedPasses(s)] = value.walkedPasses[s] ?: 0
        }
        (0..23).forEach { hour -> p[watchedAt(hour)] = value.watchedByHour[hour] ?: 0 }
    }

    suspend fun saveDaily(value: GuardDaily) {
        context.dataStore.edit { p -> writeDaily(p, value, LocalDate.now()) }
    }

    /** Merge inside the edit, not before it: a choice may race the service's save. */
    suspend fun saveGateDaily(value: GuardDaily) {
        context.dataStore.edit { p ->
            val today = LocalDate.now()
            val current = readDaily(p)
            val next = mergeGuardDaily(current, value)
            writeDaily(p, if (next.date < today.toString()) GuardDaily(today.toString()) else next, today)
        }
    }

    suspend fun startPass(surface: GuardSurface, minutes: Int, now: Long) {
        require(minutes in `in`.tuwi.yogaphone.resist.ResistanceLadder.PASS_MINUTES)
        context.dataStore.edit { p ->
            val today = LocalDate.now()
            if (isStrict(read(p), today)) return@edit
            val current = readDaily(p).takeIf { it.date == today.toString() } ?: GuardDaily(today.toString())
            surface.family().forEach { s -> p[passUntil(s)] = now + minutes * 60_000L; p[passMinutes(s)] = minutes }
            p[lastPass] = minutes
            writeDaily(p, current.copy(passes = current.passes + (surface to ((current.passes[surface] ?: 0) + 1))), today)
        }
    }

    /** Spend earned steps and open the whole surface family. Walked passes never raise the resistance ladder. */
    suspend fun startWalkedPass(surface: GuardSurface, minutes: Int, now: Long): Boolean =
        startWalkedPassAtRate(surface, minutes, now, null, null)

    /** The UI supplies its entitlement-filtered rate so expired Pro settings never affect a free pass. */
    suspend fun startWalkedPassAtRate(
        surface: GuardSurface,
        minutes: Int,
        now: Long,
        effectiveRate: StepRate?,
        effectiveCap: Int?,
    ): Boolean {
        require(minutes in `in`.tuwi.yogaphone.resist.ResistanceLadder.PASS_MINUTES)
        var started = false
        context.dataStore.edit { p ->
            val today = LocalDate.now()
            val prefs = read(p)
            if (!prefs.walkEnabled || (isStrict(prefs, today) && !prefs.walkingOnly)) return@edit
            val rate = effectiveRate ?: StepRate(prefs.walkStepsPerBlock, prefs.walkMinutesPerBlock)
            val cap = if (effectiveRate == null) prefs.walkDailyCapMinutes else effectiveCap
            val currentBank = readStepBank(p).takeIf { it.date == today.toString() } ?: StepBank(today.toString())
            val spent = currentBank.spend(minutes, rate, cap) ?: return@edit
            writeStepBank(p, spent, rate)
            val current = readDaily(p).takeIf { it.date == today.toString() } ?: GuardDaily(today.toString())
            surface.family().forEach { s ->
                p[passUntil(s)] = now + minutes * 60_000L
                p[passMinutes(s)] = minutes
            }
            p[lastPass] = minutes
            writeDaily(p, current.copy(walkedPasses = current.walkedPasses +
                (surface to ((current.walkedPasses[surface] ?: 0) + 1))), today)
            started = true
        }
        return started
    }

    private fun readStepBank(p: Preferences) = StepBank(
        date = p[walkDate].orEmpty(),
        baseline = p[walkBaseline] ?: 0L,
        last = p[walkLast] ?: 0L,
        carried = p[walkCarried] ?: 0L,
        spentMinutes = p[walkSpent] ?: 0,
        lastSampleAtMillis = p[walkSampleAt] ?: 0L,
    )

    val stepBank = context.dataStore.data.map(::readStepBank).distinctUntilChanged()

    val weeklyWalk = context.dataStore.data.map { p ->
        p[walkHistory].orEmpty().mapNotNull { row ->
            val v = row.split('|')
            if (v.size != 4) return@mapNotNull null
            WalkHistoryEntry(v[0], v[1].toLongOrNull() ?: return@mapNotNull null,
                v[2].toIntOrNull() ?: return@mapNotNull null,
                v[3].toIntOrNull() ?: return@mapNotNull null)
        }.sortedBy { it.date }
    }

    suspend fun recordStepSample(
        counter: Long,
        sampledAtMillis: Long = System.currentTimeMillis(),
        date: LocalDate = LocalDate.now(),
        effectiveRate: StepRate? = null,
    ) {
        context.dataStore.edit { p ->
            val prefs = read(p)
            val rate = effectiveRate ?: StepRate(prefs.walkStepsPerBlock, prefs.walkMinutesPerBlock)
            val next = readStepBank(p).sample(counter, date.toString(), sampledAtMillis)
            writeStepBank(p, next, rate)
        }
    }

    private fun writeStepBank(p: MutablePreferences, bank: StepBank, rate: StepRate) {
        p[walkDate] = bank.date
        p[walkBaseline] = bank.baseline
        p[walkLast] = bank.last
        p[walkCarried] = bank.carried
        p[walkSpent] = bank.spentMinutes
        p[walkSampleAt] = bank.lastSampleAtMillis
        val cutoff = runCatching { LocalDate.parse(bank.date).minusDays(6) }.getOrNull()
        val rows = p[walkHistory].orEmpty().filter { row ->
            cutoff == null || runCatching { !LocalDate.parse(row.substringBefore('|')).isBefore(cutoff) }.getOrDefault(false)
        }.filterNot { it.substringBefore('|') == bank.date }.toMutableSet()
        if (bank.date.isNotEmpty()) {
            val earned = bank.earnedMinutes(rate)
            rows += "${bank.date}|${bank.stepsToday}|$earned|${bank.spentMinutes}"
        }
        p[walkHistory] = rows.sortedByDescending { it.substringBefore('|') }.take(7).toSet()
    }

    suspend fun recordResisted(surface: GuardSurface) {
        context.dataStore.edit { p ->
            val today = LocalDate.now()
            val current = readDaily(p).takeIf { it.date == today.toString() } ?: GuardDaily(today.toString())
            writeDaily(p, current.copy(resisted = current.resisted + (surface to ((current.resisted[surface] ?: 0) + 1))), today)
        }
    }

    /** Consume an expired pass once for its whole family, keeping the correct duration. */
    suspend fun consumeExpiredPass(surface: GuardSurface, now: Long): Int? {
        var minutes: Int? = null
        context.dataStore.edit { p ->
            val prefs = read(p)
            val expiry = prefs.passExpiry(surface)
            if (expiry > 0 && expiry <= now) {
                minutes = surface.family().firstNotNullOfOrNull { prefs.passMinutes[it]?.takeIf { n -> n > 0 } }
                surface.family().forEach { p.remove(passUntil(it)); p.remove(passMinutes(it)) }
            }
        }
        return minutes
    }

    suspend fun pruneBlockHistory(today: LocalDate = LocalDate.now()) {
        context.dataStore.edit { p ->
            val current = readDaily(p)
            writeDaily(p, current.takeIf { it.date == today.toString() } ?: GuardDaily(today.toString()), today)
        }
    }

    suspend fun clearHistory() {
        context.dataStore.edit { p ->
            p.remove(history); p.remove(passHistory); p.remove(resistHistory); p.remove(walkedHistory); p[day] = ""
            p.remove(walkHistory); p.remove(walkDate); p.remove(walkBaseline); p.remove(walkLast)
            p.remove(walkCarried); p.remove(walkSpent); p.remove(walkSampleAt)
            p.remove(lastPass)
            GuardSurface.entries.forEach {
                p[blocks(it)] = 0; p[used(it)] = 0L; p[passes(it)] = 0; p[resisted(it)] = 0
                p[watched(it)] = 0
                p[walkedPasses(it)] = 0
                p.remove(passUntil(it)); p.remove(passMinutes(it))
            }
            (0..23).forEach { p[watchedAt(it)] = 0 }
        }
    }

    /** Returns the last milestone fired for [today], or 0 if it's a new day. */
    suspend fun milestoneLast(today: String): Int {
        val prefs = context.dataStore.data.first() ?: return 0
        val storedDate = prefs[milestoneDate].orEmpty()
        return if (storedDate == today) prefs[milestoneLast] ?: 0 else 0
    }

    /** Records [m] as the last milestone fired for [today]. Returns 0 if it was a new day (so the caller knows it reset). */
    suspend fun recordMilestone(today: String, m: Int) {
        context.dataStore.edit { p ->
            p[milestoneDate] = today
            p[milestoneLast] = m
        }
    }
}
