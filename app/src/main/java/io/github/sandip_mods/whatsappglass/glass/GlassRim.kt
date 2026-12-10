package io.github.sandip_mods.whatsappglass.glass

import android.graphics.BlendMode
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RuntimeShader
import io.github.sandip_mods.whatsappglass.settings.GlassParams
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * The bright rim of a glass shape (Kyant0/backdrop's Highlight.Default): a
 * thin stroke tinted by [Shaders.HIGHLIGHT] and added (PLUS) onto what's below.
 */
internal class GlassRim(private val density: Float) {

    private val shader = RuntimeShader(Shaders.HIGHLIGHT)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
        blendMode = BlendMode.PLUS
        shader = this@GlassRim.shader
        val blur = GlassParams.RIM_WIDTH_DP * density / 2f
        if (blur > 0f) maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
    }

    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
    }

    fun drawEdge(canvas: Canvas, path: Path, alpha: Float, dark: Boolean = true) {
        if (alpha <= 0f) return
        edgePaint.color = if (dark) Color.WHITE else LIGHT_EDGE
        edgePaint.alpha = (alpha * 255).roundToInt().coerceIn(0, 255)
        edgePaint.strokeWidth = ceil(GlassParams.RIM_WIDTH_DP * density) * 2f
        canvas.drawPath(path, edgePaint)
    }

    fun draw(canvas: Canvas, path: Path, w: Float, h: Float, radius: Float, alpha: Float) {
        if (GlassParams.RIM_WIDTH_DP <= 0f || alpha <= 0f) return
        paint.alpha = (alpha * 255).roundToInt().coerceIn(0, 255)
        paint.strokeWidth = ceil(GlassParams.RIM_WIDTH_DP * density) * 2f
        shader.setFloatUniform("size", w, h)
        shader.setFloatUniform("cornerRadii", floatArrayOf(radius, radius, radius, radius))
        shader.setColorUniform("color", Color.WHITE)
        shader.setFloatUniform("angle", Math.toRadians(GlassParams.RIM_ANGLE_DEG.toDouble()).toFloat())
        shader.setFloatUniform("falloff", GlassParams.RIM_FALLOFF)
        canvas.drawPath(path, paint)
    }

    private companion object {
        const val LIGHT_EDGE = 0xFF1E293B.toInt()
    }
}
