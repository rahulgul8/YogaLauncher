package `in`.tuwi.yogaphone.wallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import `in`.tuwi.yogaphone.ui.theme.Tokens

/** Draws Yoga's plain wallpapers from a look's tokens. */
object WallpaperRenderer {
    const val WIDTH = 1080
    const val HEIGHT = 2400

    /** The home wallpaper: the look's background with a faint lift at the top. */
    fun home(tokens: Tokens): Bitmap = base(tokens)

    /** The lock wallpaper: the same base with one line in the lower third, clear of the keyguard clock. */
    fun lock(tokens: Tokens, line: String?): Bitmap {
        val bitmap = base(tokens)
        if (line.isNullOrBlank()) return bitmap
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tokens.text.toArgb()
            textSize = 58f
            letterSpacing = 0.01f
        }
        val width = WIDTH - 2 * 120
        val layout = StaticLayout.Builder.obtain(line, 0, line.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(3)
            .setEllipsize(android.text.TextUtils.TruncateAt.END).build()
        val canvas = Canvas(bitmap)
        canvas.translate(120f, HEIGHT * 0.70f)
        layout.draw(canvas)
        return bitmap
    }

    private fun base(tokens: Tokens): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(tokens.background.toArgb())
        val lift = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(WIDTH / 2f, 0f, HEIGHT * 0.55f, tokens.raised.toArgb(), tokens.background.toArgb(), Shader.TileMode.CLAMP)
            alpha = 150
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), lift)
        return bitmap
    }
}
