package `in`.tuwi.yogaphone.ui.shop

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import `in`.tuwi.yogaphone.YogaApplication
import `in`.tuwi.yogaphone.guard.GuardDaily
import `in`.tuwi.yogaphone.later.LaterDay
import `in`.tuwi.yogaphone.shop.AttentionInvoice
import `in`.tuwi.yogaphone.shop.EveningPolicy
import `in`.tuwi.yogaphone.shop.Invoice
import `in`.tuwi.yogaphone.story.StoryState
import `in`.tuwi.yogaphone.ui.theme.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Tonight's ledger on home from 19:00 (ADR 0021): laters, tonight's chapter and the attention invoice. */
@Composable
fun EveningLedger(app: YogaApplication) {
    val scope = rememberCoroutineScope()
    val owner = LocalLifecycleOwner.current
    var show by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val daily = app.guardPrefs.daily.first()
            val later = app.laterLedger.today.first()
            val closed = app.shopPrefs.eveningClosed.first()
            show = app.shopPrefs.enabled.first() && EveningPolicy.shouldShow(LocalTime.now(), LocalDate.now().toString(),
                daily.date, daily.blocks.values.sum(), later.count, closed)
        }
    }
    if (show) Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).background(MaterialTheme.colorScheme.tertiary, CircleShape))
        Spacer(Modifier.width(12.dp))
        Text("Tonight's ledger is ready", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        YogaTextButton("Later", { show = false; scope.launch { app.shopPrefs.closeEvening(LocalDate.now().toString()) } }, muted = true)
        YogaTextButton("Read", { open = true; show = false; scope.launch { app.shopPrefs.closeEvening(LocalDate.now().toString()) } })
    }
    if (open) {
        val daily by app.guardPrefs.daily.collectAsState(initial = GuardDaily())
        val later by app.laterLedger.today.collectAsState(initial = LaterDay(LocalDate.now().toString()))
        val story by app.storyRepository.state.collectAsState(initial = null)
        LedgerSheet(daily, later, story) { open = false }
    }
}

@Composable
private fun LedgerSheet(daily: GuardDaily, later: LaterDay, story: StoryState?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val invoice = remember(daily) { AttentionInvoice.of(if (daily.date == LocalDate.now().toString()) daily.resisted else emptyMap()) }
    val layer = rememberGraphicsLayer()
    YogaSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 28.dp)) {
            YogaEyebrow(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)),
                Modifier.padding(start = ScreenMargin, top = 8.dp, bottom = 10.dp))
            Text("Tonight's ledger", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(horizontal = ScreenMargin))
            Text(when {
                later.count == 0 -> "No laters today."
                later.cameBack == 0 -> "You said later ${times(later.count)} and never came back for it."
                else -> "You said later ${times(later.count)}. You came back for ${later.cameBack}."
            }, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 12.dp))
            if (invoice.lines.isNotEmpty()) {
                Box(Modifier.drawWithContent { layer.record { this@drawWithContent.drawContent() }; drawLayer(layer) }) {
                    InvoiceCard(invoice)
                }
                YogaTextButton("Share the invoice", {
                    scope.launch { runCatching { shareImage(context, layer.toImageBitmap().asAndroidBitmap()) } }
                }, Modifier.padding(horizontal = ScreenMargin))
            }
            story?.let { s ->
                YogaSection(s.chapter.title, Modifier.padding(top = 12.dp))
                s.chapter.lines.forEachIndexed { i, line ->
                    val shown = i < s.progress.revealed
                    Text(line, style = MaterialTheme.typography.bodyLarge.copy(fontStyle = if (shown) FontStyle.Normal else FontStyle.Italic),
                        color = if (shown) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 6.dp))
                }
                YogaNote("Bright lines are the ones you unlocked by saying later.", Modifier.padding(horizontal = ScreenMargin))
            }
            YogaTextButton("Done", onDismiss, Modifier.align(Alignment.End).padding(end = ScreenMargin))
        }
    }
}

@Composable
private fun InvoiceCard(invoice: Invoice) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    // Lining figures only: these numbers sit in sentences, where fixed-width digits read "≈10" as "≈ 1 0".
    val num = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "lnum")
    YogaCard {
        YogaEyebrow("Invoice · attention not sold")
        invoice.lines.forEach { l ->
            Text("To ${l.company}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
            Text("${l.skips} ${if (l.company == "Google") "Shorts" else "Reels or Status"} skipped · ≈${l.minutesKept} min kept · ≈${l.adsRefused} ads refused",
                style = num, color = muted)
        }
        YogaHairline(Modifier.padding(vertical = 12.dp), inset = 0.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Total kept", style = MaterialTheme.typography.titleMedium)
            Text("≈${invoice.minutesKept} min · ≈${invoice.adsRefused} ads", style = num)
        }
        Text("Amount paid in attention: 0", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.padding(top = 8.dp))
        Text("Estimates: about ${AttentionInvoice.MINUTES_PER_SKIP} min per skip and one ad every couple of minutes.\n— Yoga Phone",
            style = MaterialTheme.typography.bodySmall, color = muted, modifier = Modifier.padding(top = 8.dp))
    }
}

private fun times(n: Int) = when (n) { 1 -> "once"; 2 -> "twice"; else -> "$n times" }

private fun shareImage(context: Context, bitmap: Bitmap) {
    val dir = File(context.cacheDir, "share").apply { mkdirs() }
    val file = File(dir, "invoice.png")
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
    val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_TEXT, "My invoice for the attention I didn't sell today.")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = android.content.ClipData.newRawUri("invoice", uri)
    context.startActivity(Intent.createChooser(send, "Share the invoice")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
}
