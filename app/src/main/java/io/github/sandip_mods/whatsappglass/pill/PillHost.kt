package io.github.sandip_mods.whatsappglass.pill

import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import android.view.ViewGroup
import io.github.sandip_mods.whatsappglass.core.Wa
import io.github.sandip_mods.whatsappglass.settings.Settings

/**
 * The pill mounted on a bar: the view in the overlay and its motion, with
 * the geometry kept up to date. Used by the bottom bar, side rail, and
 * the companion app preview.
 */
internal class PillHost(
    private val bar: ViewGroup,
    private val tabs: List<View>,
    private val vertical: Boolean,
    initialIndex: Int,
    renderThread: Boolean,
    private val capsule: (RectF) -> Boolean,
) {
    val view = PillView(bar.context)
    val motion = PillMotion(view, initialIndex, renderThread)
    private val capsuleRect = RectF()
    private val tabRect = Rect()

    private var signature = IntArray(0)
    private var scratch = IntArray(0)

    fun attach() {
        bar.overlay.add(view)
        refresh()
    }

    fun detach() {
        motion.stop()
        bar.overlay.remove(view)
    }

    fun refresh() {
        if (tabs.isEmpty() || bar.width == 0) return
        if (!vertical && !capsule(capsuleRect)) return
        val size = 6 + tabs.size * 5
        if (scratch.size != size) scratch = IntArray(size)
        val s = scratch
        s[0] = bar.width
        s[1] = bar.height
        s[2] = capsuleRect.top.toRawBits()
        s[3] = capsuleRect.bottom.toRawBits()
        s[4] = Settings.version
        s[5] = if (vertical) 1 else 0
        val contentF = RectF()
        tabs.forEachIndexed { i, t ->
            tabRect.set(0, 0, t.width, t.height)
            try {
                bar.offsetDescendantRectToMyCoords(t, tabRect)
            } catch (_: Throwable) {
                tabRect.set(t.left, t.top, t.right, t.bottom)
            }
            s[6 + i * 5] = tabRect.left
            s[7 + i * 5] = tabRect.top
            s[8 + i * 5] = t.width
            s[9 + i * 5] = t.height
            s[10 + i * 5] = if (Wa.contentBounds(t, contentF)) contentF.width().toInt() else 0
        }
        if (s.contentEquals(signature) && motion.geometry != null) {
            motion.keepRestBounds()
            return
        }
        scratch = signature
        signature = s
        motion.updateGeometry(PillGeometry.of(bar, tabs, vertical, capsuleRect))
    }
}
