package `in`.tuwi.yogaphone.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import `in`.tuwi.yogaphone.YogaApplication
import `in`.tuwi.yogaphone.ui.theme.ScreenMargin
import `in`.tuwi.yogaphone.ui.theme.YogaChip
import `in`.tuwi.yogaphone.ui.theme.YogaChipRow
import `in`.tuwi.yogaphone.ui.theme.YogaDialog
import `in`.tuwi.yogaphone.ui.theme.YogaEyebrow
import `in`.tuwi.yogaphone.ui.theme.YogaNote
import `in`.tuwi.yogaphone.ui.theme.YogaPrimaryButton
import `in`.tuwi.yogaphone.ui.theme.YogaSection
import `in`.tuwi.yogaphone.ui.theme.YogaSheet
import `in`.tuwi.yogaphone.ui.theme.YogaSwitchRow
import `in`.tuwi.yogaphone.ui.theme.YogaTextButton
import `in`.tuwi.yogaphone.ui.theme.YogaTextField
import `in`.tuwi.yogaphone.wallpaper.LockLinePolicy
import `in`.tuwi.yogaphone.wallpaper.WallpaperController
import `in`.tuwi.yogaphone.wallpaper.WallpaperState
import kotlinx.coroutines.launch

internal const val RECENT_INTENTIONS = "intentions"

/** Appearance section: Yoga wallpaper for home and lock, and what the lock line says. */
@Composable
fun WallpaperSettings() {
    val context = LocalContext.current
    val app = context.applicationContext as YogaApplication
    val scope = rememberCoroutineScope()
    val state by app.wallpaperPrefs.state.collectAsState(initial = WallpaperState())
    var confirm by remember { mutableStateOf(false) }

    fun change(block: suspend () -> Unit) = scope.launch { block(); WallpaperController.refreshSoon(context) }

    Column(Modifier.fillMaxWidth()) {
        YogaSection("Wallpaper and lock screen")
        YogaSwitchRow(
            "Yoga wallpaper", state.enabled,
            { on -> if (on) confirm = true else change { app.wallpaperPrefs.setEnabled(false) } },
            summary = "A plain wallpaper in your look for home and lock, so switching apps never flashes a different colour.",
        )
        if (state.enabled) {
            YogaSwitchRow("Line on the lock screen", state.lockLine, { v -> change { app.wallpaperPrefs.setLockLine(v) } },
                summary = "Today's intention, else yesterday's note, else the date.")
            if (state.lockLine) YogaSwitchRow("Show allowance left", state.allowanceLeft, { v -> change { app.wallpaperPrefs.setAllowanceLeft(v) } },
                summary = "Adds minutes left, such as \"42 min left\". Anyone holding your phone can read the lock screen, so it is off by default.")
        }
        YogaNote("Yoga only changes the wallpaper while it is your home app.")
    }
    if (confirm) YogaDialog(
        "Use Yoga wallpaper?", "Replace wallpaper",
        { confirm = false; change { app.wallpaperPrefs.setEnabled(true) } },
        { confirm = false },
    ) {
        Text(
            "This replaces your current home and lock wallpaper. On Android 15 and later Yoga cannot restore the old one; " +
                "you would pick it again in your phone's wallpaper settings.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Home line that asks for today's intention, or shows it. Tapping opens the sheet; recents come back as chips. */
@Composable
fun IntentionPrompt() {
    val context = LocalContext.current
    val app = context.applicationContext as YogaApplication
    val scope = rememberCoroutineScope()
    val state by app.wallpaperPrefs.state.collectAsState(initial = WallpaperState())
    var open by remember { mutableStateOf(false) }
    if (!state.enabled || !state.lockLine) return
    val today = state.intentionToday()

    YogaTextButton(today ?: "Set today's intention", { open = true }, muted = today != null,
        modifier = Modifier.padding(bottom = 4.dp))

    if (open) {
        val recent = rememberRecentEntries(RECENT_INTENTIONS)
        var text by remember { mutableStateOf(today.orEmpty()) }
        fun save() {
            val clean = LockLinePolicy.cleanIntention(text)
            if (clean.isEmpty()) return
            recordRecentEntry(context, RECENT_INTENTIONS, recent, clean)
            scope.launch { app.wallpaperPrefs.setIntention(clean); WallpaperController.refreshSoon(context) }
            open = false
        }
        YogaSheet({ open = false }) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
                YogaEyebrow("Today", Modifier.padding(horizontal = ScreenMargin, vertical = 8.dp))
                Text("What matters today?", style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 4.dp))
                YogaNote("One line. It shows on your lock screen until midnight.")
                YogaTextField(text, { text = it.take(LockLinePolicy.MAX_INTENTION) }, "Intention",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { save() }))
                if (recent.value.isNotEmpty()) YogaChipRow {
                    recent.value.forEach { YogaChip(it, text == it, onClick = { text = it }) }
                }
                Spacer(Modifier.size(12.dp))
                YogaPrimaryButton("Save", ::save, Modifier.padding(horizontal = ScreenMargin).fillMaxWidth(), enabled = text.isNotBlank())
            }
        }
    }
}
