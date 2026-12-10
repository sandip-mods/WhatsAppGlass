package io.github.sandip_mods.whatsappglass.pill

import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import io.github.sandip_mods.whatsappglass.core.Wa
import io.github.sandip_mods.whatsappglass.settings.GlassParams
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Where the pill can be: tab centers along the bar, adaptive per-tab widths
 * derived from each tab's actual icon+label bounds (smaller for Chats/Calls/You,
 * wider for Updates/Communities), and clamped safely inside the capsule.
 */
internal class PillGeometry(
    private val centers: FloatArray,
    private val baseAlong: Float,
    private val widthFactors: FloatArray,
    private val acrossStart: Float,
    private val acrossEnd: Float,
    private val insetAlong: Float,
    private val liftPx: Float,
    val vertical: Boolean,
    val density: Float,
) {
    val count: Int get() = centers.size

    val stepPx: Float get() = if (count < 2) 0f else abs(centers[1] - centers[0])

    val liftFactor: Float
        get() {
            val across = acrossEnd - acrossStart
            return if (across <= 0f) 1f else (across + liftPx) / across
        }

    fun centerAt(pos: Double): Float {
        if (count <= 1) return if (count == 1) centers[0] else 0f
        val p = pos.coerceIn(0.0, (count - 1).toDouble())
        val a = floor(p).toInt().coerceAtMost(count - 2)
        val f = (p - a).toFloat()
        return centers[a] + (centers[a + 1] - centers[a]) * f
    }

    fun widthFactorAt(pos: Double): Float {
        if (vertical || count == 0) return 1f
        if (count == 1) return widthFactors[0]
        val p = pos.coerceIn(0.0, (count - 1).toDouble())
        val a = floor(p).toInt().coerceAtMost(count - 2)
        val f = (p - a).toFloat()
        return widthFactors[a] + (widthFactors[a + 1] - widthFactors[a]) * f
    }

    fun offsetAt(pos: Double): Float = centerAt(pos) - centers[0]

    fun restRect(out: Rect): Boolean {
        if (count == 0) return false
        if (baseAlong <= 0f || acrossEnd <= acrossStart) return false
        val a0 = (centers[0] - baseAlong / 2).roundToInt()
        val a1 = (centers[0] + baseAlong / 2).roundToInt()
        val c0 = acrossStart.roundToInt()
        val c1 = acrossEnd.roundToInt()
        if (vertical) out.set(c0, a0, c1, a1) else out.set(a0, c0, a1, c1)
        return true
    }

    fun sameAs(other: PillGeometry?): Boolean =
        other != null && other.vertical == vertical && other.baseAlong == baseAlong &&
            other.acrossStart == acrossStart && other.acrossEnd == acrossEnd &&
            other.insetAlong == insetAlong && other.liftPx == liftPx &&
            other.centers.contentEquals(centers) && other.widthFactors.contentEquals(widthFactors)

    companion object {
        private const val CONTENT_SIDE_PAD_DP = 12f
        private const val MIN_PILL_WIDTH_DP = 52f

        fun of(bar: View, tabs: List<View>, vertical: Boolean, capsule: RectF): PillGeometry {
            val density = bar.resources.displayMetrics.density
            fun dp(v: Float) = v * density
            val rect = RectF()
            val centers = FloatArray(tabs.size) { i ->
                Wa.rectIn(bar, tabs[i], rect)
                if (vertical) rect.centerY() else rect.centerX()
            }
            if (vertical) {
                val inset = dp(GlassParams.RAIL_PILL_INSET_H_DP)
                val insetAlong = dp(GlassParams.PILL_INSET_V_DP)
                val slot0 = if (tabs.isNotEmpty()) tabs[0].height - 2 * insetAlong else 0f
                val factors = FloatArray(tabs.size) { i ->
                    val s = tabs[i].height - 2 * insetAlong
                    if (slot0 > 0f) s / slot0 else 1f
                }
                return PillGeometry(
                    centers, slot0.coerceAtLeast(1f), factors, inset, bar.width - inset,
                    insetAlong = insetAlong, liftPx = dp(GlassParams.PILL_LIFT_DP),
                    vertical = true, density = density,
                )
            }

            val insetV = dp(GlassParams.PILL_INSET_V_DP)
            val insetH = dp(GlassParams.PILL_INSET_H_DP)
            val padPx = dp(CONTENT_SIDE_PAD_DP) * 2f
            val minW = dp(MIN_PILL_WIDTH_DP)
            val maxPerTab = FloatArray(tabs.size) { i ->
                val maxLeftSpan = (centers[i] - (capsule.left + insetH)) * 2f
                val maxRightSpan = ((capsule.right - insetH) - centers[i]) * 2f
                minOf(maxLeftSpan, maxRightSpan).coerceAtLeast(minW)
            }
            val desiredWidths = FloatArray(tabs.size) { i ->
                val raw = if (Wa.contentBounds(tabs[i], rect)) {
                    maxOf(minW, rect.width() + padPx)
                } else {
                    (tabs[i].width - 2 * insetH).coerceAtLeast(minW)
                }
                raw.coerceAtMost(maxPerTab[i])
            }
            val baseAlong = (if (desiredWidths.isNotEmpty()) desiredWidths[0] else minW).coerceAtLeast(1f)
            val factors = FloatArray(tabs.size) { i ->
                (desiredWidths[i] / baseAlong).coerceIn(0.65f, 1.85f)
            }
            return PillGeometry(
                centers, baseAlong, factors, capsule.top + insetV, capsule.bottom - insetV,
                insetAlong = insetH, liftPx = dp(GlassParams.PILL_LIFT_DP),
                vertical = false, density = density,
            )
        }
    }
}
