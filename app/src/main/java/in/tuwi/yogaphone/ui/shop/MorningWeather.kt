package `in`.tuwi.yogaphone.ui.shop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import `in`.tuwi.yogaphone.YogaApplication
import `in`.tuwi.yogaphone.ui.theme.*
import `in`.tuwi.yogaphone.weather.Forecast
import `in`.tuwi.yogaphone.weather.UrgeForecast
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

/** Plans offered before the person has typed any of their own. */
val STARTER_PLANS = listOf("Step outside", "Make chai", "Call someone", "Read a page")

/** The morning forecast on home (ADR 0021, urge weather): likely hours today and one if-then plan. */
@Composable
fun MorningWeather(app: YogaApplication) {
    val scope = rememberCoroutineScope()
    val owner = LocalLifecycleOwner.current
    var forecast by remember { mutableStateOf<Forecast?>(null) }
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val today = LocalDate.now()
            val closed = app.weatherPrefs.morningClosed.first() == today.toString()
            val on = app.shopPrefs.enabled.first()
            val f = UrgeForecast.forecast(app.urgeLog.history.first(), today)
            forecast = f.takeIf { on && !closed && !it.learning && it.storms.isNotEmpty() && LocalTime.now().hour in 5..13 }
        }
    }
    val f = forecast ?: return
    fun close() { forecast = null; scope.launch { app.weatherPrefs.closeMorning(LocalDate.now().toString()) } }
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).background(MaterialTheme.colorScheme.tertiary, CircleShape))
        Spacer(Modifier.width(12.dp))
        Text("Today's weather: storms around ${f.storms.joinToString(" and ") { UrgeForecast.label(it.hour) }}",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        YogaTextButton("Plan", { open = true })
    }
    if (open) WeatherSheet(app, f) { open = false; close() }
}

@Composable
private fun WeatherSheet(app: YogaApplication, forecast: Forecast, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    val plan by app.weatherPrefs.planToday.collectAsState(initial = null)
    val recent by app.weatherPrefs.recentPlans.collectAsState(initial = emptyList())
    var draft by remember(plan) { mutableStateOf(plan.orEmpty()) }
    YogaSheet(onDismissRequest = onDone) {
        Column(Modifier.fillMaxWidth().padding(bottom = 28.dp)) {
            YogaEyebrow("Urge weather", Modifier.padding(start = ScreenMargin, top = 8.dp, bottom = 10.dp))
            Text("Storms around ${forecast.storms.joinToString(" and ") { UrgeForecast.label(it.hour) }}",
                style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(horizontal = ScreenMargin))
            Text("From your last ${forecast.daysOfData} days. It's a forecast, not a verdict.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 8.dp))
            HourBars(forecast, Modifier.padding(horizontal = ScreenMargin, vertical = 12.dp))
            YogaSection("When it comes, I'll…")
            YogaChipRow(Modifier.padding(horizontal = ScreenMargin)) {
                (recent + STARTER_PLANS).distinctBy { it.lowercase() }.take(5).forEach { p ->
                    YogaChip(p, plan.equals(p, true), { draft = p; scope.launch { app.weatherPrefs.setPlan(p) } })
                }
            }
            YogaTextField(draft, { draft = it.take(60) }, "Or your own", placeholder = "water the plants")
            YogaPrimaryButton(if (draft.isBlank()) "Done" else "Keep this plan", {
                scope.launch { if (draft.isNotBlank()) app.weatherPrefs.setPlan(draft); onDone() }
            }, Modifier.fillMaxWidth().padding(horizontal = ScreenMargin))
        }
    }
}

@Composable
private fun HourBars(forecast: Forecast, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val max = (forecast.hourly.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    val stormHours = forecast.storms.map { it.hour }.toSet()
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(56.dp).semantics { contentDescription = "Likely hours through the day" }) {
            val w = size.width / 24f
            forecast.hourly.forEachIndexed { h, v ->
                val bh = (size.height * (v / max)).toFloat().coerceAtLeast(2.dp.toPx())
                drawRoundRect(if (h in stormHours) c.tertiary else c.outlineVariant,
                    Offset(h * w + w * 0.15f, size.height - bh), Size(w * 0.7f, bh), CornerRadius(2.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(0, 6, 12, 18, 23).forEach { Text(UrgeForecast.label(it), style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant) }
        }
    }
}
