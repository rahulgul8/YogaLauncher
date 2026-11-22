package `in`.tuwi.yogaphone.ui

import android.content.Context
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import `in`.tuwi.yogaphone.ui.theme.YogaTextButton
import java.time.LocalDate

object BreakSuggestionLedger {
    fun claim(context: Context, slot: String, date: LocalDate = LocalDate.now()): Boolean {
        val prefs = context.getSharedPreferences("planned_break_suggestions", Context.MODE_PRIVATE)
        val key = "shown_$slot"
        val today = date.toString()
        if (prefs.getString(key, null) == today) return false
        prefs.edit().putString(key, today).apply()
        return true
    }
}

@Composable
fun DailyBreakSuggestion(slot: String, text: String, onPlanBreak: () -> Unit) {
    val context = LocalContext.current
    val today = LocalDate.now()
    val show = remember(slot, today) { BreakSuggestionLedger.claim(context, slot, today) }
    if (!show) return
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f))
        YogaTextButton("Plan a break", onPlanBreak)
    }
}
