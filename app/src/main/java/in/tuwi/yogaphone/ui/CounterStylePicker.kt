package `in`.tuwi.yogaphone.ui

import android.provider.Settings
import android.widget.ImageView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import `in`.tuwi.yogaphone.guard.CounterIconDrawable
import `in`.tuwi.yogaphone.guard.CounterSound
import `in`.tuwi.yogaphone.guard.GuardStyle
import `in`.tuwi.yogaphone.ui.theme.YogaChip
import `in`.tuwi.yogaphone.ui.theme.YogaChipRow

/** Shared counter look and sound control used during onboarding and in Guard settings. */
@Composable
fun CounterStylePicker(
    style: GuardStyle,
    sound: CounterSound,
    onStyle: (GuardStyle) -> Unit,
    onSound: (CounterSound) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(GuardStyle.entries, key = { it.name }) { option ->
                val selected = option == style
                Surface(
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.width(88.dp).clickable { onStyle(option) },
                ) {
                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CounterPreview(option)
                        Text(counterStyleName(option), style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1)
                    }
                }
            }
        }
        Text("Counter sound", style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(horizontal = 16.dp))
        YogaChipRow {
            CounterSound.entries.forEach { option ->
                YogaChip(counterSoundName(option), option == sound, onClick = { onSound(option) })
            }
        }
    }
}

@Composable
private fun CounterPreview(style: GuardStyle) {
    val context = LocalContext.current
    val drawable = remember(style) { CounterIconDrawable(style).apply { count = 12 } }
    val animationsOn = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
    AndroidView(
        factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER; setImageDrawable(drawable) } },
        update = { if (animationsOn) drawable.start() else drawable.stop() },
        modifier = Modifier.size(64.dp),
    )
    DisposableEffect(drawable) { onDispose { drawable.stop() } }
}
