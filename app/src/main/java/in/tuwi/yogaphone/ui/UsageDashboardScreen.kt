package `in`.tuwi.yogaphone.ui

import `in`.tuwi.yogaphone.pro.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.tuwi.yogaphone.data.AppModel
import `in`.tuwi.yogaphone.data.db.UsageAggregateEntity
import `in`.tuwi.yogaphone.data.db.PlannedBreakEntity
import `in`.tuwi.yogaphone.insights.GoalDone
import `in`.tuwi.yogaphone.guard.GuardDaily
import `in`.tuwi.yogaphone.guard.GuardSurface
import `in`.tuwi.yogaphone.ui.theme.*
import `in`.tuwi.yogaphone.usage.*
import java.time.LocalDate

private fun minutesLabel(minutes: Long): String = if (minutes >= 60) "${minutes / 60} h ${minutes % 60} m" else "$minutes min"

data class CategoryUsage(
    val id: String?,
    val name: String,
    val minutes: Long,
    val apps: List<Pair<String, Long>>,
)

fun categoryBreakdown(
    rows: List<UsageAggregateEntity>,
    categoryOf: Map<String, String>,
    names: Map<String, String>,
): List<CategoryUsage> = rows.groupBy { categoryOf[it.packageName] }
    .map { (id, values) ->
        val apps = values.groupBy { it.packageName }
            .map { (pkg, appRows) -> pkg to appRows.sumOf { it.foregroundMinutes } }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<String, Long>> { it.second }.thenBy { it.first })
        CategoryUsage(id, id?.let { names[it] } ?: "Other", apps.sumOf { it.second }, apps)
    }
    .filter { it.minutes > 0 }
    .sortedWith(compareByDescending<CategoryUsage> { it.minutes }.thenBy { it.name })

/**
 * Usage details (L-F4). Day view: one day with an hourly chart, stepping back through the week. Week view: one bar
 * per day; tapping a bar narrows everything below to that day. Both list apps, finished goals and unlocks.
 */
@Composable
fun UsageDashboardScreen(state: UsageUiState, viewModel: UsageViewModel, onBack: () -> Unit, onSettings: () -> Unit,
    openDetails: Boolean = false, categoryNames: Map<String, String> = emptyMap(), blockedToday: Int = 0,
    resistedToday: Int = 0, plannedBreaks: List<PlannedBreakEntity> = emptyList(), startWeekly: Boolean = false, onGreyscale: () -> Unit = {},
    shortsDaily: GuardDaily = GuardDaily(), scrollToShorts: Boolean = false,
    onWeeklyReviewLeave: (daysWithin: Int, knownDays: Int, minutes: Long) -> Unit = { _, _, _ -> }) {
    val s = state.snapshot
    val today = s.date
    var weekly by remember { mutableStateOf(startWeekly) }
    var weeklyOpened by remember { mutableStateOf(startWeekly) }
    var insights by remember { mutableStateOf(false) }
    var day by remember(today) { mutableStateOf(today) }
    var weekPick by remember(today) { mutableStateOf<LocalDate?>(null) }
    var hourPick by remember(day) { mutableStateOf<Int?>(null) }
    var selected by remember { mutableStateOf<AppModel?>(null) }
    var details by remember(openDetails) { mutableStateOf(openDetails) }
    var expandedCategory by remember { mutableStateOf<String?>(null) }
    val access = LocalProAccess.current
    val p = state.preferences
    val allowance = state.rules.firstOrNull { it.scope == "TOTAL" && it.enabled }
    val weekDays = remember(today) { UsageDetails.weekDays(today) }
    val dayDetails by produceState(emptyMap<LocalDate, UsageDayDetails>(), s) { value = viewModel.weekDetails(today) }

    // The day everything below describes; null means the whole week.
    val focusDay: LocalDate? = if (weekly) weekPick else day
    fun rawFor(d: LocalDate): List<UsageAggregateEntity> = if (d == today) s.today else s.week.filter { it.date == d.toString() }
    fun countedFor(d: LocalDate): List<UsageAggregateEntity> =
        if (d == today) s.allowanceToday() else s.allowanceWeek().filter { it.date == d.toString() }
    val rows = focusDay?.let(::rawFor) ?: s.week
    val countedRows = focusDay?.let(::countedFor) ?: s.allowanceWeek()
    val eligible = countedRows.filter { it.eligible }.sumOf { it.foregroundMinutes }
    val total = rows.sumOf { it.foregroundMinutes }
    val recorded = focusDay == null || focusDay == today || focusDay.toString() in s.knownDays || rows.isNotEmpty()
    // The headline counts only allowance apps, so say which, and give the all-apps total beside it.
    val scope = if (p.counts == AllowanceCounts.DISTRACTING) "on distracting apps" else "on apps except essentials"
    val byApp = UsageDetails.appMinutes(rows)
    val maximum = byApp.firstOrNull()?.second?.coerceAtLeast(1) ?: 1
    val dailyEligible = UsageDetails.dailyEligible(s.allowanceWeek(), weekDays, s.knownDays)
    val excessWeek = allowance?.let { rule -> dailyEligible.filterNotNull().sumOf { (it - rule.dailyAllowanceMinutes).coerceAtLeast(0) } } ?: 0
    val daysWithin = allowance?.let { rule -> s.knownDays.count { known ->
        s.allowanceWeek().filter { it.date == known && it.eligible }.sumOf { it.foregroundMinutes } <= rule.dailyAllowanceMinutes
    } } ?: 0
    val goals: List<Pair<LocalDate, GoalDone>> = (focusDay?.let { listOf(it) } ?: weekDays)
        .flatMap { d -> dayDetails[d]?.goals.orEmpty().map { d to it } }
    val unlocks: Int? = when {
        focusDay == today -> s.unlocksToday ?: dayDetails[today]?.unlocks
        focusDay != null -> dayDetails[focusDay]?.unlocks
        else -> weekDays.mapNotNull { dayDetails[it]?.unlocks }.takeIf { it.isNotEmpty() }?.sum()
    }
    val weeklyFacts by rememberUpdatedState(Triple(daysWithin, s.knownDays.size, s.allowanceWeek().filter { it.eligible }.sumOf { it.foregroundMinutes }))
    val weeklyExit by rememberUpdatedState(onWeeklyReviewLeave)
    DisposableEffect(Unit) { onDispose { if (weeklyOpened) weeklyFacts.let { weeklyExit(it.first, it.second, it.third) } } }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val numbers = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "lnum, tnum")
    val listState = rememberLazyListState()
    val breakRows = plannedBreaks.mapNotNull { value ->
        val end = minOf(value.endMillis, value.endedEarlyAt ?: Long.MAX_VALUE, System.currentTimeMillis())
        if (end <= value.startMillis) return@mapNotNull null
        val days = focusDay?.let { listOf(it) } ?: weekDays
        val millis = days.sumOf { d ->
            val startDay = d.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            val endDay = d.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            (minOf(end, endDay) - maxOf(value.startMillis, startDay)).coerceAtLeast(0)
        }
        ((millis + 30_000L) / 60_000L).takeIf { it > 0 }?.let { value.name to it }
    }
    val shorts = shortsDaily.takeIf { it.date == today.toString() } ?: GuardDaily(date = today.toString())
    val shortsTotal = shorts.watched.values.sum()
    val resistedShorts = shorts.resisted.values.sum() + shorts.blocks.values.sum()
    val showShorts = focusDay == today && (shortsTotal > 0 || resistedShorts > 0 || scrollToShorts)
    // Items before "Shorts today": introduction, planned breaks, range, picker, headline, chart, budget, the split (2) and rules.
    val shortsSectionIndex = 4 + breakRows.size + (if (s.access) 1 else 0) + (if (recorded && s.access) 1 else 0) +
        (if (recorded && s.access && total > 0) 2 else 0) + 1
    LaunchedEffect(scrollToShorts, s.access, recorded) {
        if (scrollToShorts && showShorts) listState.scrollToItem(shortsSectionIndex)
    }

    val moments by produceState<UsageMoments?>(null, day, s.access, s.today.sumOf { it.foregroundMinutes }) {
        value = if (s.access) viewModel.moments(day) else null
    }
    // Where the time went: apps the allowance counts, essentials, and everything else.
    val countedPackages = countedRows.filter { it.eligible }.map { it.packageName }.toSet()
    val essentialMinutes = rows.filter { it.packageName in s.essentialPackages && it.packageName !in countedPackages }.sumOf { it.foregroundMinutes }
    val otherMinutes = (total - eligible - essentialMinutes).coerceAtLeast(0)
    val countedLabel = if (p.counts == AllowanceCounts.DISTRACTING) "Distracting" else "Counted"

    YogaScreen("Usage", onBack, state = listState) {
        item(key = "feature-introduction") { UsageIntroduction() }
        breakRows.forEachIndexed { index, (name, minutes) ->
            item(key = "planned-break:$index:$name") { YogaNote("$name · ${minutesLabel(minutes)}") }
        }
        item(key = "range") {
            YogaChipRow {
                YogaChip("Day", !weekly && !insights, onClick = { weekly = false; insights = false })
                YogaChip("Last 7 days", weekly && !insights, onClick = { weekly = true; insights = false; weeklyOpened = true })
                YogaChip("Insights", insights, onClick = { insights = true; weekly = false })
            }
        }
        item(key = "picker") {
            if (!weekly) DayStepper(UsageDetails.dayTitle(day, today),
                UsageDetails.canStepBack(day, today), UsageDetails.canStepForward(day, today),
                onBack = { day = UsageDetails.step(day, -1, today) }, onForward = { day = UsageDetails.step(day, 1, today) })
            else Row(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin).heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(weekPick?.let { UsageDetails.dayTitle(it, today) } ?: "Last 7 days", style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
                if (weekPick != null) YogaTextButton("Whole week", { weekPick = null }, muted = true)
            }
        }
        // Header (design B): the whole phone, then how much of it went on distracting apps.
        item(key = "headline") {
            Column(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin, vertical = 8.dp)) {
                Text(if (recorded && s.access) minutesLabel(total) else "—",
                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "lnum, tnum"),
                    color = MaterialTheme.colorScheme.onBackground)
                val body = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "lnum, tnum")
                Text(when {
                    !recorded -> "This day wasn't recorded"
                    focusDay == null -> "on your phone this week · ${minutesLabel(eligible)} $scope"
                    else -> "on your phone · ${minutesLabel(eligible)} $scope"
                }, style = body, color = muted)
            }
        }
        if (insights) {
            usageInsights(moments, dayDetails[day]?.hours, state, today == day, muted, onGreyscale)
            item(key = "insights-method") { YogaNote("Read from Android's activity events on this phone. Opens count each time an app comes to the front.") }
            return@YogaScreen
        }
        if (s.access) item(key = "chart") {
            if (!weekly) {
                val hours = dayDetails[day]?.hours ?: List(24) { 0L }
                UsageBarChart(hours, List(24) { if (it % 6 == 0) "%02d".format(it) else "" }, hourPick, null,
                    "Minutes $scope each hour", { hourPick = if (hourPick == it) null else it }, Modifier.padding(top = 12.dp))
                Text(hourPick?.let { "${UsageDetails.hourRange(it)} · ${minutesLabel(hours[it])} $scope" } ?: "Tap a bar to see that hour",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "lnum, tnum"), color = muted, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenMargin, vertical = 8.dp))
            } else {
                val picked = weekPick?.let { weekDays.indexOf(it) }?.takeIf { it >= 0 }
                UsageBarChart(dailyEligible, weekDays.map(UsageDetails::dayInitial), picked,
                    allowance?.dailyAllowanceMinutes?.toLong(), "Minutes $scope each day of the last week",
                    { index -> weekPick = weekDays[index].takeIf { it != weekPick } }, Modifier.padding(top = 12.dp))
                Text(if (allowance != null) "Dashed line: your daily allowance. Tap a day to see it." else "Tap a day to see it.",
                    style = MaterialTheme.typography.bodySmall, color = muted, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenMargin, vertical = 8.dp))
            }
        }
        // Budget (design A): time left against the allowance, or how the day or week went against it.
        if (recorded && s.access) item(key = "budget") {
            Column(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin, vertical = 8.dp)) {
                val title = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "lnum, tnum")
                if (allowance == null) {
                    YogaRow("Set a daily allowance", summary = "See how much time you have left each day", onClick = onSettings)
                } else if (focusDay == null) {
                    // A week's total is never compared against a daily allowance: count the days that went over instead.
                    val overDays = dailyEligible.count { it != null && it > allowance.dailyAllowanceMinutes }
                    Text(if (overDays == 0) "Within your limit every day" else "$overDays ${if (overDays == 1) "day" else "days"} past your limit",
                        style = title, color = if (overDays == 0) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.tertiary)
                    Text("${minutesLabel(allowance.dailyAllowanceMinutes.toLong())} a day $scope", style = numbers, color = muted,
                        modifier = Modifier.padding(top = 4.dp))
                } else {
                    val limit = allowance.dailyAllowanceMinutes.toLong()
                    val over = eligible - limit
                    Text(when {
                        over > 0 -> "${minutesLabel(over)} past your limit"
                        focusDay == today -> "${minutesLabel(-over)} left"
                        else -> "Within your limit"
                    }, style = title, color = if (over > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onBackground)
                    YogaProgress(eligible.toFloat() / limit.coerceAtLeast(1), Modifier.padding(top = 12.dp), overLimit = over > 0)
                    Text("${minutesLabel(eligible)} of your ${minutesLabel(limit)} $scope", style = numbers, color = muted,
                        modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        if (recorded && s.access && total > 0) item(key = "split-title") { YogaSection("Where the time went") }
        if (recorded && s.access && total > 0) item(key = "split") {
            Column(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin)) {
                SplitBar(listOf(eligible to MaterialTheme.colorScheme.primary, essentialMinutes to MaterialTheme.colorScheme.onSurfaceVariant,
                    otherMinutes to MaterialTheme.colorScheme.outlineVariant))
                Text(buildList {
                    add("$countedLabel ${minutesLabel(eligible)}")
                    if (essentialMinutes > 0) add("Essential ${minutesLabel(essentialMinutes)}")
                    if (otherMinutes > 0) add("Other ${minutesLabel(otherMinutes)}")
                }.joinToString(" · "), style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "lnum, tnum"),
                    color = muted, modifier = Modifier.padding(top = 8.dp))
            }
        }
        item(key = "rules") { YogaTextButton("Edit usage rules", onSettings, Modifier.padding(horizontal = TextButtonInset)) }
        if (showShorts) {
            item(key = "shorts-title") { YogaSection("Shorts today") }
            item(key = "shorts-total") {
                Column(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin, vertical = 8.dp)) {
                    Text("$shortsTotal", style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "lnum, tnum"),
                        color = MaterialTheme.colorScheme.onBackground)
                    Text("Shorts, Reels and Status videos watched today", style = MaterialTheme.typography.bodyLarge, color = muted)
                }
            }
            val shortRows = listOf(
                "YouTube" to (shorts.watched[GuardSurface.YOUTUBE] ?: 0),
                "Instagram" to (shorts.watched[GuardSurface.INSTAGRAM] ?: 0),
                "WhatsApp Status" to (shorts.watched[GuardSurface.WHATSAPP_STATUS] ?: 0),
                "Browser" to ((shorts.watched[GuardSurface.BROWSER_YOUTUBE] ?: 0) +
                    (shorts.watched[GuardSurface.BROWSER_INSTAGRAM] ?: 0)),
            )
            items(shortRows, key = { "shorts:${it.first}" }) { (name, count) ->
                YogaRow(name, trailing = { Text(count.toString(), style = numbers, color = muted) })
            }
            item(key = "shorts-hours") {
                val hours = List(24) { (shorts.watchedByHour[it] ?: 0).toLong() }
                UsageBarChart(hours, List(24) { if (it % 6 == 0) "%02d".format(it) else "" }, null, null,
                    "Short videos watched each hour today", {}, Modifier.padding(top = 8.dp), height = 112.dp)
            }
            item(key = "shorts-resisted") { YogaNote("Resisted $resistedShorts times today") }
        }
        if (focusDay == today) {
            item(key = "urgent") { YogaNote("Urgent opens today: ${state.urgentAccess.usedOn(today.toString())} of ${UrgentAccessPolicy.MAX_PER_DAY}") }
            if (access.allows(ProFeature.LEARNING_VIDEOS)) item(key = "learning") {
                YogaRow("Learning time today", trailing = { Text(minutesLabel(s.learningSecondsToday / 60),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) })
            }
            if (resistedToday > 0) item(key = "resisted") { YogaNote("Resisted the pause $resistedToday times today.") }
        }
        if (focusDay == null && access.allows(ProFeature.LEARNING_VIDEOS)) item(key = "learning-week") {
            YogaRow("Learning time", summary = "Last 7 days", trailing = { Text(minutesLabel(s.learningSecondsWeek / 60),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) })
        }
        if (goals.isNotEmpty()) {
            item(key = "goals-title") { YogaSection("Goals done") }
            items(goals.withIndex().toList(), key = { "goal:${it.index}" }) { (_, entry) ->
                val (d, goal) = entry
                YogaRow(goal.title, summary = buildString {
                    if (focusDay == null) append(UsageDetails.dayTitle(d, today)).append(" · ")
                    append(if (goal.kind == GoalDone.Kind.FOCUS) "Focus · " else "Timebox · ")
                    append(UsageDetails.goalLine(goal))
                })
            }
        }
        when {
            state.loading -> item { YogaNote("Reading usage…") }
            !s.access -> item { UsageAccessCard() }
            focusDay == today && !s.available -> item { YogaNote(s.error ?: "Usage data is unavailable."); YogaTextButton("Try again", viewModel::refresh, Modifier.padding(horizontal = TextButtonInset)) }
            focusDay == null && s.knownDays.isEmpty() -> item { YogaNote("No saved days yet. Your history will build as Yoga measures your days.") }
            !recorded -> item { YogaNote("Yoga has no saved usage for this day. Days are saved while Usage access is on.") }
            else -> {
                if (access.allows(ProFeature.VALUE_OF_TIME) && p.timeValueEnabled && allowance != null && (focusDay == null || focusDay == today)) item(key = "value") {
                    val minutes = if (focusDay == null) excessWeek else s.evaluation.overall?.excessMinutes ?: 0
                    Text("Time value · ${TimeValueCalculator().format(minutes, p.hourlyAmount(), p.currency)}",
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "lnum, tnum"), color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 18.dp))
                    YogaNote("Counts only time past your daily allowance. $TIME_VALUE_EXPLANATION")
                    YogaTextButton("How this is calculated", { details = true }, Modifier.padding(horizontal = TextButtonInset), muted = true)
                }
                val categories = categoryBreakdown(rows, s.categoryOf, categoryNames)
                if (categories.isNotEmpty()) {
                    item(key = "categories-title") { YogaSection("Categories") }
                    categories.forEach { category ->
                        val categoryKey = category.id ?: "__other__"
                        item(key = "category:$categoryKey") {
                            YogaRow(category.name, summary = "${category.apps.size} ${if (category.apps.size == 1) "app" else "apps"}",
                                onClick = { expandedCategory = if (expandedCategory == categoryKey) null else categoryKey },
                                trailing = { Text(minutesLabel(category.minutes), style = MaterialTheme.typography.bodyMedium, color = muted) })
                        }
                        if (expandedCategory == categoryKey) {
                            items(category.apps, key = { "category-app:$categoryKey:${it.first}" }) { (pkg, minutes) ->
                                val label = state.apps.firstOrNull { it.appPackage == pkg }?.displayLabel ?: s.appLabels[pkg] ?: "App"
                                YogaRow(label, modifier = Modifier.padding(start = 16.dp),
                                    trailing = { Text(minutesLabel(minutes), style = MaterialTheme.typography.bodyMedium, color = muted) })
                            }
                        }
                    }
                }
                if (byApp.isEmpty()) item(key = "apps-empty") { YogaNote("No foreground app time was recorded in this period.") }
                val (countedApps, otherApps) = byApp.partition { it.first in countedPackages }
                val opens = if (focusDay == day && !weekly) moments?.opens.orEmpty() else emptyMap()
                for ((group, list) in listOf("$countedLabel apps" to countedApps, "Other apps" to otherApps)) {
                if (list.isEmpty()) continue
                item(key = "apps-title:$group") { YogaSection(group) }
                items(list, key = { "app:${it.first}" }) { (pkg, minutes) ->
                    val app = state.apps.firstOrNull { it.appPackage == pkg }
                    Column(Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(enabled = app != null) { selected = app }
                        .padding(horizontal = ScreenMargin, vertical = 12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f, fill = false).padding(end = 12.dp)) {
                                Text(app?.displayLabel ?: s.appLabels[pkg] ?: "App", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                Text(listOfNotNull(
                                    when { pkg in s.essentialPackages -> "Essential"; app?.isDistracting == true -> "Distracting"; else -> "Normal" },
                                    opens[pkg]?.let { "$it ${if (it == 1) "open" else "opens"}" },
                                ).joinToString(" · "), style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "lnum, tnum"), color = muted)
                            }
                            Text(minutesLabel(minutes), style = numbers, color = muted)
                        }
                        YogaProgress(minutes.toFloat() / maximum, Modifier.padding(top = 10.dp))
                    }
                }
                }
                if (focusDay == null) item(key = "week-note") { YogaNote("${s.knownDays.size} of 7 days recorded. Missing days are not treated as zero. Historical eligibility is saved when sampled; comparisons use your current daily allowance.") }
            }
        }
        item(key = "method") { YogaNote("Yoga counts foreground app time from Android's activity events. Lock screen, Yoga, home apps and System UI are excluded; simultaneous multi-window apps can overlap. Learning video stays in all-app time but not the allowance. Whole-minute storage can differ by up to about a minute.") }
    }
    selected?.let { UsageAppSheet(it, state, viewModel) { selected = null } }
    if (details && access.allows(ProFeature.VALUE_OF_TIME)) TimeValueDetailsSheet(state, { details = false }, viewModel::snooze)
}

/** One thick bar split into parts; zero parts take no space. */
@Composable
private fun SplitBar(parts: List<Pair<Long, androidx.compose.ui.graphics.Color>>) {
    val shown = parts.filter { it.first > 0 }
    Row(Modifier.fillMaxWidth().height(8.dp).clip(androidx.compose.foundation.shape.CircleShape),
        horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        shown.forEach { (minutes, color) ->
            Box(Modifier.weight(minutes.toFloat()).fillMaxHeight().background(color))
        }
    }
}

/**
 * Insights (design B's stats): the longest stretch, pickups, the first look, the most-opened app and the hardest
 * hours of the day, each with one line of context. Shown under the day header, for the day in the stepper.
 */
private fun androidx.compose.foundation.lazy.LazyListScope.usageInsights(
    moments: UsageMoments?, hours: List<Long>?, state: UsageUiState, isToday: Boolean,
    muted: androidx.compose.ui.graphics.Color, onGreyscale: () -> Unit,
) {
    fun label(pkg: String) = state.apps.firstOrNull { it.appPackage == pkg }?.displayLabel ?: state.snapshot.appLabels[pkg] ?: "An app"
    val time = java.time.format.DateTimeFormatter.ofLocalizedTime(java.time.format.FormatStyle.SHORT)
    fun clock(millis: Long) = java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault()).toLocalTime().format(time)
    if (moments == null) {
        item(key = "insights-empty") { YogaNote("Insights need Usage access, and Android keeps the details for about a week.") }
        return
    }
    item(key = "insights-title") { YogaSection("Moments that mattered") }
    moments.longest?.let { stretch ->
        item(key = "insight-longest") {
            InsightRow("Longest stretch", minutesLabel(stretch.millis / 60_000), "${label(stretch.packageName)}, from ${clock(stretch.startAt)}", muted)
        }
    }
    if (moments.pickups > 0) item(key = "insight-pickups") {
        val gap = if (isToday) moments.minutesBetweenPickups(System.currentTimeMillis()) else null
        InsightRow("Pickups", moments.pickups.toString(), gap?.let { "About every $it minutes" } ?: "Times you unlocked the phone", muted)
    }
    moments.firstPickupAt?.let { first ->
        item(key = "insight-first") { InsightRow("First look", clock(first), "Your first unlock of the day", muted) }
    }
    moments.opens.maxByOrNull { it.value }?.let { (pkg, count) ->
        item(key = "insight-opened") { InsightRow("Most opened", "$count×", label(pkg), muted) }
    }
    hours?.let(UsageMoments::hardestWindow)?.let { (startHour, share) ->
        item(key = "insight-hardest") {
            val range = java.time.LocalTime.of(startHour, 0).format(time) + "–" + java.time.LocalTime.of((startHour + 3) % 24, 0).format(time)
            InsightRow("Hardest time", range, "$share% of the day's distracting time", muted)
            if (startHour >= 19) YogaTextButton("Turn the phone grey at bedtime", onGreyscale, Modifier.padding(horizontal = TextButtonInset))
        }
    }
}

@Composable
private fun InsightRow(title: String, value: String, detail: String, muted: androidx.compose.ui.graphics.Color) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = ScreenMargin, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onBackground)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = muted)
        }
        Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "lnum, tnum"), color = MaterialTheme.colorScheme.onBackground)
    }
}

/** "‹ Yesterday ›": steps one day at a time through the stored week, like Digital Wellbeing's date switcher. */
@Composable
private fun DayStepper(title: String, canBack: Boolean, canForward: Boolean, onBack: () -> Unit, onForward: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin - 12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack, enabled = canBack) {
            Icon(YogaIcons.Back, contentDescription = "Previous day",
                tint = if (canBack) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant)
        }
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        IconButton(onForward, enabled = canForward) {
            Icon(YogaIcons.ChevronRight, contentDescription = "Next day",
                tint = if (canForward) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
