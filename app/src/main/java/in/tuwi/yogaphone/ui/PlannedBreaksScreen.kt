package `in`.tuwi.yogaphone.ui

import androidx.compose.ui.Modifier
import `in`.tuwi.yogaphone.pro.*
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import `in`.tuwi.yogaphone.data.AppModel
import `in`.tuwi.yogaphone.data.db.PlannedBreakEntity
import `in`.tuwi.yogaphone.focus.BreakChange
import `in`.tuwi.yogaphone.focus.BreakDraft
import `in`.tuwi.yogaphone.focus.BreakPolicy
import `in`.tuwi.yogaphone.focus.BreakViolation
import `in`.tuwi.yogaphone.focus.FocusUiState
import `in`.tuwi.yogaphone.focus.FocusViewModel
import `in`.tuwi.yogaphone.focus.SaveBreakResult
import `in`.tuwi.yogaphone.focus.isActive
import `in`.tuwi.yogaphone.focus.isCancelledBeforeStart
import `in`.tuwi.yogaphone.focus.selectedApps
import `in`.tuwi.yogaphone.focus.toWindow
import `in`.tuwi.yogaphone.pro.ProFeature
import `in`.tuwi.yogaphone.ui.theme.ScreenMargin
import `in`.tuwi.yogaphone.ui.theme.TextButtonInset
import `in`.tuwi.yogaphone.ui.theme.YogaCheckRow
import `in`.tuwi.yogaphone.ui.theme.YogaChip
import `in`.tuwi.yogaphone.ui.theme.YogaChipRow
import `in`.tuwi.yogaphone.ui.theme.YogaDialog
import `in`.tuwi.yogaphone.ui.theme.YogaNote
import `in`.tuwi.yogaphone.ui.theme.YogaPrimaryButton
import `in`.tuwi.yogaphone.ui.theme.YogaRow
import `in`.tuwi.yogaphone.ui.theme.YogaScreen
import `in`.tuwi.yogaphone.ui.theme.YogaSecondaryButton
import `in`.tuwi.yogaphone.ui.theme.YogaSheet
import `in`.tuwi.yogaphone.ui.theme.YogaSwitchRow
import `in`.tuwi.yogaphone.ui.theme.YogaTextButton
import `in`.tuwi.yogaphone.ui.theme.YogaTextField
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale
import java.text.DateFormat

@Composable
fun PlannedBreaksScreen(state: FocusUiState, apps: List<AppModel>, viewModel: FocusViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val access = LocalProAccess.current
    val now = state.now
    val zone = ZoneId.systemDefault()
    val (weekStart, weekEnd) = BreakPolicy.weekBounds(now, zone)
    val thisWeek = state.plannedBreaks.count { it.startMillis in weekStart until weekEnd && !it.isCancelledBeforeStart() }
    val visible = state.plannedBreaks.filter { (it.endedEarlyAt ?: it.endMillis) > now }.sortedBy { it.startMillis }
    var editing by remember { mutableStateOf<PlannedBreakEntity?>(null) }
    var adding by remember { mutableStateOf(false) }

    YogaScreen("Planned breaks", onBack) {
        item { YogaNote(if (access.allows(ProFeature.MORE_BREAKS)) "$thisWeek this week · unlimited with Pro" else "$thisWeek of 2 this week") }
        if (visible.isEmpty()) item { YogaNote("No upcoming breaks. Plan time ahead for a film, match or call.") }
        items(visible, key = { "break:${it.id}" }) { value ->
            val start = Instant.ofEpochMilli(value.startMillis).atZone(zone)
            val end = Instant.ofEpochMilli(value.endMillis).atZone(zone)
            val status = if (value.isActive(now)) "Now · until ${time(end.toLocalTime())}" else
                "${start.toLocalDate().format(DateTimeFormatter.ofPattern("EEE d MMM"))} · ${time(start.toLocalTime())}–${time(end.toLocalTime())}"
            YogaRow(value.name, summary = status, onClick = { editing = value })
        }
        item {
            YogaPrimaryButton("Plan a break", { adding = true },
                Modifier.fillMaxWidth().padding(horizontal = ScreenMargin, vertical = 12.dp))
        }
    }

    if (adding || editing != null) BreakEditorSheet(state, apps, viewModel, editing, onDismiss = {
        adding = false; editing = null
    })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BreakEditorSheet(
    state: FocusUiState,
    apps: List<AppModel>,
    viewModel: FocusViewModel,
    initial: PlannedBreakEntity?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val defaults = remember { viewModel.breakDefaults() }
    fun next(day: DayOfWeek): LocalDate = (0L..6L).map(today::plusDays).first { it.dayOfWeek == day }
    val defaultDay = next(defaults.first ?: DayOfWeek.SATURDAY)
    val initialStart = initial?.let { Instant.ofEpochMilli(it.startMillis).atZone(zone) }
    val initialEnd = initial?.let { Instant.ofEpochMilli(it.endMillis).atZone(zone) }
    var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "Movie night") }
    var day by remember(initial?.id) { mutableStateOf(initialStart?.toLocalDate() ?: defaultDay) }
    var startMinute by remember(initial?.id) { mutableIntStateOf(initialStart?.toLocalTime()?.toSecondOfDay()?.div(60) ?: defaults.second ?: 20 * 60) }
    var endMinute by remember(initial?.id) { mutableIntStateOf(initialEnd?.toLocalTime()?.toSecondOfDay()?.div(60) ?: defaults.third ?: 23 * 60) }
    var allApps by remember(initial?.id) { mutableStateOf(initial?.apps == null || initial.apps == "ALL") }
    var chosen by remember(initial?.id) { mutableStateOf(initial?.selectedApps().orEmpty()) }
    var includeShorts by remember(initial?.id) { mutableStateOf(initial?.includeShorts ?: false) }
    var picking by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<BreakDraft?>(null) }
    val recentNames = rememberRecentEntries(RECENT_BREAK_NAMES)
    val distracting = apps.filter { state.isDistracting(it.appPackage) }.distinctBy { it.appPackage }
    val requestNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun millis(date: LocalDate, minute: Int) = date.atTime(LocalTime.of(minute / 60, minute % 60)).atZone(zone).toInstant().toEpochMilli()
    fun draft(): BreakDraft {
        val start = initial?.startMillis ?: millis(day, startMinute)
        var end = millis(day, endMinute)
        if (end <= start) end = millis(day.plusDays(1), endMinute)
        return BreakDraft(initial?.id ?: 0, name.trim(), start, end, if (allApps) null else chosen,
            includeShorts, initial?.createdAt ?: System.currentTimeMillis())
    }
    fun save(value: BreakDraft) {
        viewModel.saveBreak(value) { result ->
            when (result) {
                is SaveBreakResult.Saved -> {
                    recordRecentEntry(context, RECENT_BREAK_NAMES, recentNames, value.name)
                    if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    onDismiss()
                }
                is SaveBreakResult.Rejected -> error = validationMessage(result.validation.violations)
                SaveBreakResult.Missing -> error = "That break no longer exists."
            }
        }
    }

    YogaSheet(onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
            Text(if (initial == null) "Plan a break" else initial.name, style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 12.dp))
            YogaNote("Breaks start at least 2 hours from now and last up to 4 hours.")
            YogaTextField(name, { name = it.take(40) }, "Name")
            YogaChipRow {
                (recentNames.value + listOf("Movie night", "Match", "Gaming", "Family call")).distinct().take(7).forEach {
                    YogaChip(it, name == it, onClick = { name = it })
                }
            }
            if (initial == null) {
                YogaChipRow { (0L..6L).map(today::plusDays).forEach { choice ->
                    YogaChip(choice.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()), day == choice, onClick = { day = choice })
                } }
            } else YogaNote("Starts ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(initial.startMillis))}")
            Row(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (initial == null) YogaSecondaryButton("From ${time(startMinute)}", { picking = "start" }, Modifier.weight(1f))
                YogaSecondaryButton("To ${time(endMinute)}", { picking = "end" }, Modifier.weight(1f))
            }
            YogaChipRow {
                YogaChip("All distracting", allApps, onClick = { allApps = true })
                YogaChip("Choose", !allApps, onClick = { allApps = false })
            }
            if (!allApps) {
                if (distracting.isEmpty()) YogaNote("Mark apps as distracting in Settings → Your apps first.")
                distracting.forEach { app -> YogaCheckRow(app.displayLabel, app.appPackage in chosen) {
                    chosen = if (app.appPackage in chosen) chosen - app.appPackage else chosen + app.appPackage
                } }
            }
            YogaSwitchRow("Include Shorts and Reels", includeShorts, { includeShorts = it }, summary = "Off by default")
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 8.dp)) }
            YogaPrimaryButton("Save break", {
                error = null
                val value = draft()
                if (name.isBlank()) { error = "Give the break a name."; return@YogaPrimaryButton }
                if (!allApps && chosen.isEmpty()) { error = "Choose at least one app."; return@YogaPrimaryButton }
                if (initial != null && BreakPolicy.change(initial.toWindow(), value.toEntityWindow(initial)) == BreakChange.NEEDS_RESISTANCE) pending = value
                else save(value)
            }, Modifier.fillMaxWidth().padding(horizontal = ScreenMargin, vertical = 12.dp))
            initial?.let { value -> YogaTextButton(if (value.isActive(System.currentTimeMillis())) "End break early" else "Cancel break", {
                viewModel.endBreak(value.id); onDismiss()
            }, Modifier.padding(horizontal = TextButtonInset), muted = true) }
        }
    }

    picking?.let { which ->
        val current = if (which == "start") startMinute else endMinute
        val picker = rememberTimePickerState(initialHour = current / 60, initialMinute = current % 60)
        YogaDialog("Choose ${if (which == "start") "start" else "end"} time", "Set", {
            val value = picker.hour * 60 + picker.minute
            if (which == "start") startMinute = value else endMinute = value
            picking = null
        }, { picking = null }, text = { TimePicker(state = picker) })
    }
    pending?.let { value -> LoosenSheet("Make this break looser?", "A longer break or more freed apps uses the same pause as loosening a rule.",
        "change the break", { save(value); pending = null }, { pending = null }) }
}

private fun BreakDraft.toEntityWindow(initial: PlannedBreakEntity) = `in`.tuwi.yogaphone.focus.BreakWindow(
    id, startMillis, endMillis, apps, includeShorts, initial.createdAt, initial.endedEarlyAt,
)

private fun validationMessage(violations: Set<BreakViolation>): String = when {
    BreakViolation.LEAD_TIME in violations -> "Breaks start at least 2 hours from now."
    BreakViolation.DURATION in violations -> "A break can last at most 4 hours."
    BreakViolation.WEEKLY_QUOTA in violations -> "Free includes 2 breaks each week. Pro has unlimited breaks."
    BreakViolation.OVERLAP in violations -> "Only one break can be planned at a time. Choose a time that doesn't overlap."
    BreakViolation.EMPTY_APPS in violations -> "Choose at least one app."
    else -> "That break couldn't be saved."
}

private fun time(value: Int) = "%02d:%02d".format(value / 60, value % 60)
private fun time(value: LocalTime) = "%02d:%02d".format(value.hour, value.minute)
