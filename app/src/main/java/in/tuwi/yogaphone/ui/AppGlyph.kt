package `in`.tuwi.yogaphone.ui

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import `in`.tuwi.yogaphone.data.AppModel
import `in`.tuwi.yogaphone.ui.theme.YogaIcons
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val GLYPH_SIZE_PX = 96
private const val GLYPH_CACHE_SIZE = 200

private val Monochrome = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
private val MonochromeGlyphKeys = ConcurrentHashMap.newKeySet<String>()
private val GlyphCache = object : LruCache<String, ImageBitmap>(GLYPH_CACHE_SIZE) {
    override fun entryRemoved(evicted: Boolean, key: String, oldValue: ImageBitmap, newValue: ImageBitmap?) {
        if (evicted && newValue == null) MonochromeGlyphKeys.remove(key)
    }
}

private data class GlyphBitmap(val image: ImageBitmap, val isMonochromeMask: Boolean)

/** An app's own icon, desaturated. */
@Composable
fun AppGlyph(app: AppModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val tint = MaterialTheme.colorScheme.onBackground
    val glyph by produceState<GlyphBitmap?>(null, app.user, app.appPackage) {
        value = withContext(Dispatchers.IO) {
            runCatching { loadGlyph(context, app) }.getOrNull()
        }
    }
    glyph?.let {
        Image(
            bitmap = it.image,
            contentDescription = app.displayLabel,
            colorFilter = if (it.isMonochromeMask) ColorFilter.tint(tint) else Monochrome,
            modifier = if (it.isMonochromeMask) modifier else modifier.alpha(0.85f),
        )
    } ?: Icon(YogaIcons.App, contentDescription = app.displayLabel, tint = tint, modifier = modifier)
}

private fun loadGlyph(context: Context, app: AppModel): GlyphBitmap? {
    val key = glyphKey(app)
    GlyphCache.get(key)?.let { return GlyphBitmap(it, key in MonochromeGlyphKeys) }

    val drawable = loadDrawable(context, app) ?: return null
    val monochrome = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
        drawable.monochrome
    } else {
        null
    }
    val bitmap = (monochrome ?: drawable).toBitmap(GLYPH_SIZE_PX, GLYPH_SIZE_PX).asImageBitmap()
    GlyphCache.put(key, bitmap)
    if (monochrome != null) MonochromeGlyphKeys.add(key) else MonochromeGlyphKeys.remove(key)
    return GlyphBitmap(bitmap, monochrome != null)
}

private fun loadDrawable(context: Context, app: AppModel): Drawable? = runCatching {
    if (app.isWork || app.user != Process.myUserHandle()) {
        context.getSystemService(LauncherApps::class.java)
            ?.getActivityList(app.appPackage, app.user)
            ?.firstOrNull()
            ?.getIcon(0)
    } else {
        context.packageManager.getApplicationIcon(app.appPackage)
    }
}.getOrNull()

private fun glyphKey(app: AppModel): String = "${app.user.hashCode()}:${app.appPackage}"
