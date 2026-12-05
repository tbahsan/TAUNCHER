package io.github.tbahsan.tauncher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.core.graphics.drawable.toBitmap
import io.github.tbahsan.tauncher.theming.BuiltInIconStyle
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.sin

/**
 * Built-in universal icon synthesizer (v0.4.0).
 *
 * Unlike hardcoded 68-app icon packs, this renders ANY installed app into
 * Tauncher's Monochrome / Girih / Sketch / Line languages (plus their
 * brand-hue Color variants) on the fly, using Android 13+'s adaptive
 * monochrome/foreground layers and brand color extraction, cached per
 * `(packageName, style, darkMode)`.
 */
object BuiltInIconRenderer {

    private val bitmapCache = ConcurrentHashMap<String, Bitmap>()

    fun clearCache() {
        bitmapCache.clear()
    }

    fun render(
        context: Context,
        pkg: String,
        original: Drawable,
        style: BuiltInIconStyle,
        darkTheme: Boolean,
    ): Drawable {
        if (style == BuiltInIconStyle.ORIGINAL) return original
        val key = "$pkg|${style.name}|$darkTheme"
        val cached = bitmapCache[key]
        if (cached != null) {
            return BitmapDrawable(context.resources, cached)
        }

        val size = 144
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val ink = if (darkTheme) Color.parseColor("#F5F5F2") else Color.parseColor("#111111")
        val plateFill = if (darkTheme) Color.parseColor("#181818") else Color.parseColor("#FFFFFF")
        val subtlePlate = if (darkTheme) Color.parseColor("#151515") else Color.parseColor("#EFEFEB")
        val brandColor = if (style.hasColorAccent) extractBrandColor(original, ink, darkTheme) else ink

        // Draw style frame / plate
        when (style) {
            BuiltInIconStyle.MONOCHROME -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = plateFill
                    this.style = Paint.Style.FILL
                }
                canvas.drawRoundRect(RectF(6f, 6f, size - 6f, size - 6f), 34f, 34f, p)
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ink
                    alpha = 46
                    this.style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                }
                canvas.drawRoundRect(RectF(7f, 7f, size - 7f, size - 7f), 33f, 33f, border)
            }

            BuiltInIconStyle.GIRIH, BuiltInIconStyle.GIRIH_COLOR -> {
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = subtlePlate
                    this.style = Paint.Style.FILL
                }
                val oct = polygonPath(size / 2f, size / 2f, size * 0.45f, 8, 22.5)
                canvas.drawPath(oct, fillPaint)
                val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ink
                    alpha = 180
                    this.style = Paint.Style.STROKE
                    strokeWidth = 3.2f
                }
                canvas.drawPath(oct, framePaint)
                val innerStar = polygonPath(size / 2f, size / 2f, size * 0.37f, 4, 45.0)
                val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ink
                    alpha = 42
                    this.style = Paint.Style.STROKE
                    strokeWidth = 1.8f
                }
                canvas.drawPath(innerStar, starPaint)
            }

            BuiltInIconStyle.SKETCH, BuiltInIconStyle.SKETCH_COLOR -> {
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = subtlePlate
                    this.style = Paint.Style.FILL
                }
                canvas.drawRoundRect(RectF(8f, 8f, size - 8f, size - 8f), 28f, 28f, fillPaint)
                val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ink
                    alpha = 205
                    this.style = Paint.Style.STROKE
                    strokeWidth = 3.2f
                }
                canvas.drawRoundRect(RectF(8f, 8f, size - 8f, size - 8f), 28f, 28f, inkPaint)
                val wobblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ink
                    alpha = 110
                    this.style = Paint.Style.STROKE
                    strokeWidth = 2f
                    pathEffect = DashPathEffect(floatArrayOf(22f, 7f), 4f)
                }
                canvas.drawRoundRect(RectF(12f, 12f, size - 10f, size - 10f), 26f, 26f, wobblePaint)
                // Corner hatch ticks
                val hatch = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ink
                    alpha = 120
                    strokeWidth = 2f
                    strokeCap = Paint.Cap.ROUND
                }
                for (i in 0..2) {
                    val o = i * 7f
                    canvas.drawLine(18f + o, 30f, 30f + o, 18f, hatch)
                }
            }

            BuiltInIconStyle.LINE, BuiltInIconStyle.LINE_COLOR -> {
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = plateFill
                    alpha = if (darkTheme) 170 else 210
                    this.style = Paint.Style.FILL
                }
                canvas.drawCircle(size / 2f, size / 2f, size * 0.44f, fillPaint)
                val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (style.hasColorAccent) brandColor else ink
                    alpha = 215
                    this.style = Paint.Style.STROKE
                    strokeWidth = 3.2f
                }
                canvas.drawCircle(size / 2f, size / 2f, size * 0.44f, ring)
            }

            BuiltInIconStyle.ORIGINAL -> Unit
        }

        // Draw inner glyph
        val glyphTint = when {
            style.hasColorAccent -> brandColor
            else -> ink
        }
        drawGlyph(canvas, original, glyphTint, size, style == BuiltInIconStyle.MONOCHROME)

        bitmapCache[key] = bmp
        return BitmapDrawable(context.resources, bmp)
    }

    private fun drawGlyph(
        canvas: Canvas,
        original: Drawable,
        tintColor: Int,
        size: Int,
        highContrastMono: Boolean,
    ) {
        val glyphPad = (size * 0.22f).toInt()
        val glyphSize = size - glyphPad * 2

        if (original is AdaptiveIconDrawable) {
            val mono = original.monochrome
            if (mono != null) {
                val copy = mono.constantState?.newDrawable()?.mutate() ?: mono
                copy.setBounds(glyphPad - 10, glyphPad - 10, size - glyphPad + 10, size - glyphPad + 10)
                copy.colorFilter = PorterDuffColorFilter(tintColor, PorterDuff.Mode.SRC_IN)
                copy.draw(canvas)
                return
            }
            val fg = original.foreground
            if (fg != null) {
                val rawFg = fg.toBitmap(glyphSize, glyphSize, Bitmap.Config.ARGB_8888)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    colorFilter = if (highContrastMono) {
                        val cm = ColorMatrix().apply { setSaturation(0f) }
                        ColorMatrixColorFilter(cm)
                    } else {
                        PorterDuffColorFilter(tintColor, PorterDuff.Mode.SRC_ATOP)
                    }
                }
                canvas.drawBitmap(rawFg, glyphPad.toFloat(), glyphPad.toFloat(), paint)
                return
            }
        }

        // Fallback for non-adaptive drawables: desaturate or lightly tint scaled glyph
        val raw = original.toBitmap(glyphSize, glyphSize, Bitmap.Config.ARGB_8888)
        val cm = ColorMatrix().apply { setSaturation(if (highContrastMono) 0f else 0.72f) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(raw, glyphPad.toFloat(), glyphPad.toFloat(), paint)
    }

    /** Sample the original icon to pick a vibrant brand accent color, falling back to [fallback]. */
    private fun extractBrandColor(drawable: Drawable, fallback: Int, darkTheme: Boolean): Int {
        val sample = runCatching { drawable.toBitmap(24, 24, Bitmap.Config.ARGB_8888) }.getOrNull()
            ?: return fallback
        var bestColor = fallback
        var bestScore = 0f
        val hsv = FloatArray(3)
        for (y in 2 until 22 step 2) {
            for (x in 2 until 22 step 2) {
                val px = sample.getPixel(x, y)
                val a = Color.alpha(px)
                if (a < 180) continue
                Color.colorToHSV(px, hsv)
                val sat = hsv[1]
                val valB = hsv[2]
                // Prefer vivid mid-to-bright hues that remain legible on the plate
                val score = sat * (if (darkTheme) valB else (1.15f - valB * 0.4f))
                if (sat > 0.22f && valB > 0.20f && score > bestScore) {
                    bestScore = score
                    // Ensure readable brightness against plate
                    if (darkTheme && hsv[2] < 0.65f) hsv[2] = 0.85f
                    if (!darkTheme && hsv[2] > 0.72f) hsv[2] = 0.58f
                    bestColor = Color.HSVToColor(255, hsv)
                }
            }
        }
        return bestColor
    }

    private fun polygonPath(cx: Float, cy: Float, r: Float, sides: Int, startDeg: Double): Path {
        val path = Path()
        val step = 360.0 / sides
        for (i in 0 until sides) {
            val angle = Math.toRadians(startDeg + step * i)
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }
}
