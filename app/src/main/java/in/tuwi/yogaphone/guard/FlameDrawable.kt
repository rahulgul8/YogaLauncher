package `in`.tuwi.yogaphone.guard

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import android.os.SystemClock
import kotlin.math.PI
import kotlin.math.sin

/**
 * The value-of-time flame: three layered tongues (outer, middle, core) drawn with gradients, each swaying and
 * breathing on its own slow rhythm, over a soft glow. Colours come from [flameColor] (the look's warm accent), so it
 * belongs to Obsidian, Stone and Midnight Sage alike. Stopped, it shows a calm still frame.
 *
 * [intensity] 0..1 makes the flame taller and quicker as more time burns.
 */
class FlameDrawable(flameColor: Int = 0xFFE0A050.toInt()) : Drawable(), Animatable {
    var flameColor: Int = flameColor
        set(value) { field = value; shadersFor = null; invalidateSelf() }
    var intensity: Float = 0.4f
        set(value) { field = value.coerceIn(0f, 1f); invalidateSelf() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private var running = false
    private var startedAt = SystemClock.uptimeMillis()
    private var shadersFor: Pair<Int, Int>? = null
    private var shaders: List<Shader> = emptyList()
    private var glow: Shader? = null
    private var alphaValue = 255

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            invalidateSelf()
            scheduleSelf(this, SystemClock.uptimeMillis() + FRAME_MS)
        }
    }

    override fun start() {
        if (running) return
        running = true
        startedAt = SystemClock.uptimeMillis()
        scheduleSelf(tick, SystemClock.uptimeMillis() + FRAME_MS)
    }

    override fun stop() {
        running = false
        unscheduleSelf(tick)
        invalidateSelf()
    }

    override fun isRunning() = running

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        ensureShaders(w, h)
        // Seconds since start; a still frame uses a pleasing fixed moment.
        val t = if (running) (SystemClock.uptimeMillis() - startedAt) / 1000f else 0.35f
        val speed = 1f + intensity * 0.8f

        canvas.save()
        canvas.translate(b.left.toFloat(), b.top.toFloat())

        glowPaint.shader = glow
        glowPaint.alpha = (alphaValue * (0.55f + 0.15f * wave(t * speed, 0.7f, 0f))).toInt()
        canvas.drawCircle(w / 2, h * 0.72f, w * 0.62f, glowPaint)

        // Outer, middle, core: each smaller, brighter, and on its own phase so they never move in lockstep.
        val layers = listOf(
            Layer(width = 0.92f, height = 0.96f, sway = 0.09f, phase = 0f, rate = 1.1f),
            Layer(width = 0.66f, height = 0.74f, sway = 0.12f, phase = 1.7f, rate = 1.45f),
            Layer(width = 0.36f, height = 0.46f, sway = 0.07f, phase = 3.1f, rate = 1.9f),
        )
        layers.forEachIndexed { i, layer ->
            val lean = layer.sway * wave(t * layer.rate * speed, 1f, layer.phase) +
                layer.sway * 0.4f * wave(t * layer.rate * speed * 2.3f, 1f, layer.phase * 0.5f)
            val stretch = 1f + 0.06f * wave(t * layer.rate * speed * 1.6f, 1f, layer.phase + 0.8f) + intensity * 0.08f
            tongue(w, h, layer.width, (layer.height * stretch).coerceAtMost(1f), lean)
            paint.shader = shaders[i]
            paint.alpha = alphaValue
            canvas.drawPath(path, paint)
        }
        canvas.restore()
    }

    /** A teardrop tongue standing on the bottom centre, its tip pulled sideways by [lean] (fraction of width). */
    private fun tongue(w: Float, h: Float, widthFraction: Float, heightFraction: Float, lean: Float) {
        val cx = w / 2
        val base = h * 0.98f
        val half = w * widthFraction / 2
        val top = base - h * heightFraction
        val tipX = cx + lean * w
        val belly = base - (base - top) * 0.38f
        path.reset()
        path.moveTo(cx, base)
        // Left side: round belly, then a slim neck curving into the tip.
        path.cubicTo(cx - half * 1.05f, base, cx - half * 1.1f, belly, cx - half * 0.55f, belly - (base - top) * 0.22f)
        path.cubicTo(cx - half * 0.15f, top + (base - top) * 0.28f, tipX - half * 0.1f, top + (base - top) * 0.12f, tipX, top)
        // Right side, mirrored, with a small kink so it reads as a flame, not a drop.
        path.cubicTo(tipX + half * 0.05f, top + (base - top) * 0.2f, cx + half * 0.55f, top + (base - top) * 0.3f,
            cx + half * 0.6f, belly - (base - top) * 0.12f)
        path.cubicTo(cx + half * 1.12f, belly + (base - top) * 0.05f, cx + half * 1.05f, base, cx, base)
        path.close()
    }

    private fun ensureShaders(w: Float, h: Float) {
        val key = flameColor to (w.toInt() * 10_000 + h.toInt())
        if (shadersFor == key) return
        shadersFor = key
        val outerTop = withAlpha(mix(flameColor, Color.rgb(200, 60, 40), 0.35f), 0)
        val outer = mix(flameColor, Color.rgb(200, 70, 40), 0.25f)
        val middle = mix(flameColor, Color.rgb(255, 196, 90), 0.45f)
        val core = mix(flameColor, Color.rgb(255, 245, 220), 0.8f)
        shaders = listOf(
            LinearGradient(0f, h, 0f, 0f, intArrayOf(outer, outer, outerTop), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP),
            LinearGradient(0f, h, 0f, h * 0.2f, intArrayOf(middle, middle, withAlpha(middle, 40)), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP),
            LinearGradient(0f, h, 0f, h * 0.5f, intArrayOf(core, withAlpha(core, 200)), null, Shader.TileMode.CLAMP),
        )
        glow = RadialGradient(w / 2, h * 0.72f, w * 0.62f, intArrayOf(withAlpha(flameColor, 90), withAlpha(flameColor, 0)), null, Shader.TileMode.CLAMP)
    }

    override fun setAlpha(alpha: Int) { alphaValue = alpha; invalidateSelf() }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter; glowPaint.colorFilter = colorFilter; invalidateSelf() }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
    override fun getIntrinsicWidth() = -1
    override fun getIntrinsicHeight() = -1

    private data class Layer(val width: Float, val height: Float, val sway: Float, val phase: Float, val rate: Float)

    companion object {
        private const val FRAME_MS = 33L // ~30 fps is plenty for a slow flicker and kind to the battery.

        private fun wave(t: Float, rate: Float, phase: Float) = sin(2 * PI * rate * t / 2.2 + phase).toFloat()

        internal fun mix(a: Int, b: Int, f: Float): Int = Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * f).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * f).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f).toInt(),
        )

        internal fun withAlpha(color: Int, alpha: Int) = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }
}
