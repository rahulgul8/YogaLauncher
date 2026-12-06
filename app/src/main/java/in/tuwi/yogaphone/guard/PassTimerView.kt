package `in`.tuwi.yogaphone.guard

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import `in`.tuwi.yogaphone.ui.theme.Tokens
import kotlin.math.PI
import kotlin.math.sin

/** Small overlay pill showing the minutes left on a pass, with a bar that drains and a slow pulse near the end. */
@SuppressLint("ViewConstructor")
class PassTimerView(context: Context, private val tokens: Tokens) : TextView(context) {
    private var progress = 1f
    private var warmth = 0f
    private val track = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bar = RectF()
    private val density = resources.displayMetrics.density
    private val background = GradientDrawable().apply { cornerRadius = 999f * density }

    init {
        textSize = 14f
        val h = (14 * density).toInt(); val v = (9 * density).toInt()
        setPadding(h, v, h, v + (3 * density).toInt())
        setBackground(background)
        elevation = 0f
    }

    /** [pulse] is 0..1 position in the pulse cycle, or null for no pulse (calm, or animations off). */
    fun show(text: String, progress: Float, warmth: Float, pulse: Float?) {
        this.progress = progress; this.warmth = warmth
        this.text = text
        val ember = tokens.ember.toArgb()
        val base = tokens.text.toArgb()
        val colour = ColorUtils.blendARGB(base, ember, warmth)
        setTextColor(colour)
        background.setColor(tokens.raised.toArgb())
        background.setStroke(density.toInt().coerceAtLeast(1), ColorUtils.blendARGB(tokens.accent.toArgb(), ember, warmth))
        fill.color = colour
        track.color = ColorUtils.setAlphaComponent(tokens.line.toArgb(), 160)
        alpha = if (pulse == null) 1f else 0.65f + 0.35f * (0.5f + 0.5f * sin(2 * PI * pulse).toFloat())
        contentDescription = "$text on this app"
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val inset = 16 * density
        val thickness = 2.5f * density
        val bottom = height - 7 * density
        val width = (width - 2 * inset).coerceAtLeast(0f)
        bar.set(inset, bottom - thickness, inset + width, bottom)
        canvas.drawRoundRect(bar, thickness, thickness, track)
        bar.right = inset + width * progress.coerceIn(0f, 1f)
        if (bar.right > bar.left) canvas.drawRoundRect(bar, thickness, thickness, fill)
    }
}
