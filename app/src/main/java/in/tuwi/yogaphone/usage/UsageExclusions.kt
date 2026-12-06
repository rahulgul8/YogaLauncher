package `in`.tuwi.yogaphone.usage

/** Clock packages that should not inflate intentional screen-time totals. */
internal val DEFAULT_CLOCK_PACKAGES = setOf(
    "com.google.android.deskclock",
    "com.sec.android.app.clockpackage",
    "com.android.deskclock",
    "com.oneplus.deskclock",
    "com.coloros.alarmclock",
    "com.oppo.alarmclock",
    "com.miui.clock",
    "com.motorola.timeweatherwidget",
)

/** Complete default set. Android intent resolution is kept outside this pure function. */
fun defaultExclusions(resolved: Set<String>, ownPackage: String): Set<String> =
    DEFAULT_CLOCK_PACKAGES + resolved + ownPackage + NON_USER_PACKAGES

data class UsageExclusionState(
    val packages: Set<String> = emptySet(),
    val defaultsApplied: Boolean = false,
)

/** One-time migration: after this transition, removals are never silently restored. */
fun applyDefaultExclusions(state: UsageExclusionState, defaults: Set<String>): UsageExclusionState =
    if (state.defaultsApplied) state else UsageExclusionState(state.packages + defaults, defaultsApplied = true)
