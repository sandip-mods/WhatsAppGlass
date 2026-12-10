package io.github.sandip_mods.whatsappglass.bar

import android.graphics.Color
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import io.github.sandip_mods.whatsappglass.core.GlassLog
import io.github.sandip_mods.whatsappglass.core.Wa
import io.github.sandip_mods.whatsappglass.core.safe
import io.github.sandip_mods.whatsappglass.glass.CapsuleDrawable
import io.github.sandip_mods.whatsappglass.glass.Theme
import io.github.sandip_mods.whatsappglass.pill.PillFollower
import io.github.sandip_mods.whatsappglass.pill.PillHost
import io.github.sandip_mods.whatsappglass.settings.GlassParams
import java.util.WeakHashMap

/**
 * WhatsApp's side rail on tablets and wide windows (`nav_rail`): turns into a
 * vertical glass capsule with a floating sliding pill.
 */
internal class RailGlass private constructor(
    private val rail: ViewGroup,
    private val named: List<Pair<String, View>>,
) {
    private val tabs = named.map { it.second }
    private val density = rail.resources.displayMetrics.density
    private fun dp(value: Float) = value * density

    private val renderThread = GlassParams.RENDER_THREAD
    private var themeColor = colorOf(rail)
    private val transform = BarTransform(rail, vertical = true, renderThread = renderThread)
    private val capsule = CapsuleDrawable(rail, { emptyList() }, { themeColor }, transform, ::capsuleShape)
    private val pill = PillHost(rail, tabs, vertical = true, selectedIndex() ?: 0, renderThread) { false }
    private val follower = PillFollower(rail, pill.motion, ::selectedIndex) { "${named[it].first} (rail)" }
    private val tabBackgrounds = TabBackgrounds(tabs)
    private val layerHost = findFrameHost(rail)
    private val originPoint = PointF()
    private var dragLayer: DragLayer? = null
    private val originalBackground = rail.background
    private var windowObserver: ViewTreeObserver? = null
    private val capsuleRect = RectF()

    private val preDraw = ViewTreeObserver.OnPreDrawListener {
        safe("side rail frame") { onPreDraw() }
        true
    }

    private val attachListener = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) = Unit

        override fun onViewDetachedFromWindow(v: View) {
            safe("tearing down side rail") { uninstall() }
        }
    }

    private fun install() {
        installed[rail] = Unit
        rail.background = capsule
        pill.attach()
        pill.view.color = pillColor()
        if (GlassParams.PILL_DRAG && layerHost != null) {
            dragLayer = DragLayer(
                rail.context,
                rail,
                tabs,
                pill.motion,
                transform,
                vertical = true,
                barOrigin = {
                    Wa.originIn(layerHost, rail, originPoint)
                    originPoint
                },
            ).also {
                layerHost.addView(it, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            }
        }
        windowObserver = rail.viewTreeObserver.also { it.addOnPreDrawListener(preDraw) }
        rail.addOnAttachStateChangeListener(attachListener)
        GlassLog.i(
            "side rail installed (${rail.width}x${rail.height}, ${tabs.size} tabs: " +
                "${named.joinToString { it.first }}, theme #${Integer.toHexString(themeColor)})",
        )
    }

    private fun uninstall() {
        installed.remove(rail)
        windowObserver?.takeIf { it.isAlive }?.removeOnPreDrawListener(preDraw)
        rail.removeOnAttachStateChangeListener(attachListener)
        pill.detach()
        transform.reset()
        tabBackgrounds.restore()
        if (rail.background === capsule) rail.background = originalBackground
        dragLayer?.let { drag ->
            Handler(Looper.getMainLooper()).post {
                safe("removing side rail drag layer") { (drag.parent as? ViewGroup)?.removeView(drag) }
            }
        }
        dragLayer = null
    }

    private fun onPreDraw() {
        if (!rail.isShown) return
        if (rail.background !== capsule) {
            colorOf(rail).let { if (it != themeColor) themeColor = it }
            rail.background = capsule
        }
        pill.view.color = pillColor()
        tabBackgrounds.hide()
        capsuleShape(capsuleRect)
        transform.setFrame(capsuleRect, 0f)
        pill.refresh()
        follower.update()
    }

    private fun capsuleShape(out: RectF): Boolean {
        val marginH = dp(GlassParams.RAIL_CAPSULE_MARGIN_H_DP)
        val padV = dp(GlassParams.RAIL_CAPSULE_PADDING_V_DP)
        val rFirst = RectF()
        val rLast = RectF()
        Wa.rectIn(rail, tabs.first(), rFirst)
        Wa.rectIn(rail, tabs.last(), rLast)
        out.set(
            marginH,
            (rFirst.top - padV).coerceAtLeast(0f),
            rail.width - marginH,
            (rLast.bottom + padV).coerceAtMost(rail.height.toFloat()),
        )
        return out.width() > 0f && out.height() > 0f
    }

    private fun pillColor() = Theme.pillFill(themeColor, GlassParams.TINT_ALPHA, GlassParams.TINT_ALPHA_LIGHT)

    private fun selectedIndex(): Int? = Wa.selectedIndex(rail, tabs)

    companion object {
        private val installed = WeakHashMap<View, Unit>()

        fun attach(rail: ViewGroup) {
            if (!GlassParams.RAIL_GLASS || installed.containsKey(rail)) return
            if (!rail.isShown || rail.height == 0) return
            val named = Wa.findTabs(rail, vertical = true)
            if (named.size < 2) return
            RailGlass(rail, named).install()
        }

        private fun findFrameHost(rail: View): FrameLayout? {
            var cur = rail.parent
            while (cur is ViewGroup) {
                if (cur is FrameLayout) return cur
                cur = cur.parent
            }
            return rail.rootView?.findViewById(android.R.id.content)
        }

        private fun colorOf(rail: View): Int =
            listOf(rail.background, (rail.parent as? View)?.background)
                .firstNotNullOfOrNull { (it as? ColorDrawable)?.color?.takeIf { c -> Color.alpha(c) == 255 } }
                ?: Theme.backgroundColor(rail)
    }
}
