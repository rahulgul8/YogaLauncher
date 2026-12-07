package `in`.tuwi.yogaphone.ui.nine

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import `in`.tuwi.yogaphone.YogaApplication
import `in`.tuwi.yogaphone.nine.*
import `in`.tuwi.yogaphone.ui.theme.*
import `in`.tuwi.yogaphone.usage.UsageAccess
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The home line for 9:09 (ADR 0022). Only reached when BuildConfig.NINE_NINE is on. */
@Composable
fun NineNineLine(app: YogaApplication) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val settings by app.ninePrefs.settings.collectAsState(initial = null)
    var phase by remember { mutableStateOf(NinePhase.QUIET) }
    var allowed by remember { mutableStateOf(false) }
    var kept by remember { mutableStateOf(false) }
    var others by remember { mutableStateOf<Int?>(null) }
    var choosing by remember { mutableStateOf(false) }
    val current = settings ?: return

    LaunchedEffect(owner, current.joined, current.city) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                allowed = NineScreen.supported && UsageAccess.granted(context)
                phase = NineNine.phase(LocalTime.now())
                val today = LocalDate.now()
                val city = current.city
                kept = allowed && current.joined && phase == NinePhase.OVER &&
                    NineNine.kept(NineScreen.changes(context, today))
                val sink = app.nineSink
                if (kept && city != null && sink != null) {
                    if (current.reportedDate != today.toString() && sink.join(NineReport(today, NineNine.key(city))))
                        app.ninePrefs.markReported(today.toString())
                    others = NineNine.shown(sink.count(today, NineNine.key(city)))
                }
                delay(30_000)
            }
        }
    }

    val line = when {
        !allowed || phase == NinePhase.QUIET -> null
        !current.joined -> "9:09 · nine minutes, phones down".takeIf { phase == NinePhase.INVITE }
        phase == NinePhase.INVITE -> "9:09 tonight. Phone down for nine minutes."
        phase == NinePhase.RUNNING -> "It's 9:09. See you at 9:18."
        kept -> "You kept 9:09." + (others?.let { " $it phones in ${current.city} did." } ?: "")
        else -> "Tomorrow, 9:09."
    }
    if (line != null) Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).background(MaterialTheme.colorScheme.tertiary, CircleShape))
        Spacer(Modifier.width(12.dp))
        Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f))
        if (phase == NinePhase.INVITE) YogaTextButton(if (current.joined) "Change" else "Join", { choosing = true },
            muted = current.joined)
    }
    if (choosing) YogaSheet(onDismissRequest = { choosing = false }) {
        Column(Modifier.fillMaxWidth().padding(bottom = 28.dp)) {
            Text("Nine minutes at 9:09", style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 8.dp))
            YogaNote("Leave the phone locked until 9:18. Checking the time is fine.", Modifier.padding(horizontal = ScreenMargin))
            YogaSection("Your city", Modifier.padding(top = 12.dp))
            YogaChipRow {
                NineNine.cities.forEach { city ->
                    YogaChip(city, city == current.city, {
                        choosing = false
                        scope.launch { app.ninePrefs.join(city) }
                    })
                }
            }
            YogaNote(if (app.nineSink == null) "Test build: nothing is sent." else
                "On a night you keep it, Yoga sends the date, your city and +1. Nothing about you.",
                Modifier.padding(horizontal = ScreenMargin))
            if (current.joined) YogaTextButton("Leave 9:09", { choosing = false; scope.launch { app.ninePrefs.leave() } },
                Modifier.padding(horizontal = ScreenMargin), muted = true)
        }
    }
}
