package io.github.sandip_mods.whatsappglass.bar

import android.graphics.PointF
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.Trace
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import io.github.sandip_mods.whatsappglass.core.Debug
import io.github.sandip_mods.whatsappglass.core.GlassLog
import io.github.sandip_mods.whatsappglass.core.Wa
import io.github.sandip_mods.whatsappglass.core.safe
import io.github.sandip_mods.whatsappglass.glass.CapsuleDrawable
import io.github.sandip_mods.whatsappglass.glass.Theme
import io.github.sandip_mods.whatsappglass.pill.PillFollower
import io.github.sandip_mods.whatsappglass.pill.PillHost
import io.github.sandip_mods.whatsappglass.settings.GlassParams
import io.github.sandip_mods.whatsappglass.settings.Settings
import java.util.WeakHashMap

/**
 * WhatsApp's bottom navigation bar (`bottom_nav`) turned into a floating
 * translucent glass capsule with a spring-animated sliding pill.
 */
internal class TabBar private constructor(
    private val bar: ViewGroup,
    private val layerHost: FrameLayout,
    private val backdrop: Backdrop,
    private val named: List<Pair<String, View>>,
) {
    private val tabs = named.map { it.second }
    private val renderThread = GlassParams.RENDER_THREAD

    private val layout: BarLayout = if (GlassParams.FLOATING_BAR) {
        WaCapsuleLayout(bar, tabs)
    } else {
        PlainLayout(bar, tabs)
    }
    private val drawsCapsule = layout !is PlainLayout

    private var themeColor = Theme.backgroundColor(bar)
    private val transform = BarTransform(bar, vertical = false, renderThread = renderThread)
    private val capsule = CapsuleDrawable(bar, backdrop::sources, { themeColor }, transform, layout::capsule, backdrop::origin)
    private val pill = PillHost(bar, tabs, vertical = false, selectedIndex() ?: 0, renderThread, layout::capsule)
    private val follower = PillFollower(bar, pill.motion, ::selectedIndex) { named[it].first }
    private val tabBackgrounds = TabBackgrounds(tabs)
    private var dragLayer: DragLayer? = null

    private val originalBackground = bar.background
    private var windowObserver: ViewTreeObserver? = null
    private var cancelledFrames = 0
    private var settingsVersion = Settings.version
    private val capsuleRect = RectF()
    private val originPoint = PointF()
    private val loc = IntArray(2)
    private val installedAt = SystemClock.uptimeMillis()

    private var scrollAccum = 0
    private val scrollListener = ScrollBus.Listener { view, dy -> onContentScroll(view, dy) }

    private val preDraw = ViewTreeObserver.OnPreDrawListener {
        var draw = true
        Trace.beginSection("WhatsAppGlass:frame")
        safe("bar frame") { draw = onPreDraw() }
        Trace.endSection()
        draw
    }

    private val attachListener = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) = Unit

        override fun onViewDetachedFromWindow(v: View) {
            safe("tearing down bar") { uninstall("bar detached from window") }
        }
    }

    private fun install() {
        installed[bar] = this
        layout.enforce()
        if (drawsCapsule) bar.background = capsule
        tabBackgrounds.hide()
        pill.attach()
        pill.view.color = pillColor()
        if (GlassParams.PILL_DRAG) {
            dragLayer = DragLayer(
                bar.context,
                bar,
                tabs,
                pill.motion,
                transform,
                capsule = layout::capsule,
                barOrigin = {
                    Wa.originIn(layerHost, bar, originPoint)
                    originPoint
                },
            ).also {
                layerHost.addView(it, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            }
        }
        if (drawsCapsule && GlassParams.COMPACT_ON_SCROLL) ScrollBus.add(scrollListener)
        windowObserver = bar.viewTreeObserver.also { it.addOnPreDrawListener(preDraw) }
        bar.addOnAttachStateChangeListener(attachListener)
        GlassLog.i(
            "bar installed: ${layout.name}, ${bar.width}x${bar.height}, ${tabs.size} tabs " +
                "(${named.joinToString { it.first }}), theme #${Integer.toHexString(themeColor)} " +
                "(night=${Theme.isNight(bar)}), RenderThread=${pill.motion.usesRenderThread}, drag=${dragLayer != null}",
        )
    }

    private fun uninstall(reason: String) {
        if (installed[bar] !== this) return
        installed.remove(bar)
        windowObserver?.takeIf { it.isAlive }?.removeOnPreDrawListener(preDraw)
        bar.removeOnAttachStateChangeListener(attachListener)
        ScrollBus.remove(scrollListener)
        pill.detach()
        transform.reset()
        tabBackgrounds.restore()
        layout.restore()
        if (bar.background === capsule) bar.background = originalBackground
        dragLayer?.let { drag ->
            Handler(Looper.getMainLooper()).post {
                safe("removing drag layer") { (drag.parent as? ViewGroup)?.removeView(drag) }
            }
        }
        dragLayer = null
        GlassLog.i("bar torn down: $reason")
        WindowWatcher.requestScan(bar.rootView)
    }

    private fun onPreDraw(): Boolean {
        when {
            !WindowWatcher.enabled -> {
                uninstall("module disabled")
                return false
            }
            layout.stale -> {
                uninstall("WhatsApp switched bars")
                return false
            }
            !fits(bar, installed = true) -> {
                uninstall("the bar is no longer horizontal (tablet or wide window)")
                return false
            }
        }

        val color = Theme.backgroundColor(bar)
        if (color != themeColor || settingsVersion != Settings.version) {
            themeColor = color
            settingsVersion = Settings.version
            capsule.invalidateSelf()
        }
        pill.view.color = pillColor()
        if (drawsCapsule && bar.background !== capsule) bar.background = capsule
        tabBackgrounds.hide()

        layout.prepare(named.getOrNull(pill.motion.index)?.first)
        if (layout.enforce() && cancelledFrames < MAX_CANCELLED_FRAMES) {
            cancelledFrames++
            return false
        }
        cancelledFrames = 0

        if (layout.capsule(capsuleRect)) transform.setFrame(capsuleRect, layout.baseOffsetY())
        pill.refresh()
        if (follower.update()) {
            transform.setCompact(false)
            scrollAccum = 0
        }
        Trace.beginSection("WhatsAppGlass:afterLayout")
        safe("per-frame layout") {
            layout.afterLayout(currentTab(), capsuleTopInWindow(), transform.compactFraction())
        }
        Trace.endSection()
        if (drawsCapsule) capsule.updateBackdrop()
        if (transform.isAnimating()) bar.postInvalidateOnAnimation()
        return true
    }

    private fun pillColor() = Theme.pillFill(themeColor, GlassParams.TINT_ALPHA, GlassParams.TINT_ALPHA_LIGHT)

    private fun capsuleTopInWindow(): Float {
        bar.getLocationInWindow(loc)
        return loc[1] + capsuleRect.top
    }

    private fun onContentScroll(view: View, dy: Int) {
        if (SystemClock.uptimeMillis() - installedAt < INSTALL_SETTLE_MS) return
        if (!bar.isShown || currentTab() in GlassParams.NO_COMPACT_TABS || !backdrop.isBehindBar(view)) return
        if ((dy > 0) != (scrollAccum > 0)) scrollAccum = 0
        scrollAccum += dy
        val density = bar.resources.displayMetrics.density
        if (scrollAccum > GlassParams.COMPACT_TRIGGER_DP * density) {
            transform.setCompact(true)
        } else if (scrollAccum < -GlassParams.EXPAND_TRIGGER_DP * density) {
            transform.setCompact(false)
        }
    }

    private fun currentTab(): String? = selectedIndex()?.let { named.getOrNull(it)?.first }

    private fun selectedIndex(): Int? = Wa.selectedIndex(bar, tabs)

    companion object {
        private const val MAX_CANCELLED_FRAMES = 3
        private const val INSTALL_SETTLE_MS = 1200L
        private const val WIDE_WINDOW_DP = 600

        private val installed = WeakHashMap<View, TabBar>()

        fun isInstalled(bar: View) = installed.containsKey(bar)

        fun fits(bar: View, installed: Boolean): Boolean {
            if (Debug.forceTablet) return false
            if (!bar.isShown) {
                val wide = bar.resources.configuration.screenWidthDp >= WIDE_WINDOW_DP
                return installed && !wide
            }
            val w = bar.width
            val h = bar.height
            return w > 0 && h > 0 && w >= h * 2
        }

        fun install(bar: ViewGroup): Boolean {
            if (isInstalled(bar) || !fits(bar, installed = false)) return false
            val named = Wa.findTabs(bar, vertical = false)
            if (named.size < 2 || named.first().second.height == 0) return false
            val layerHost = findLayerHost(bar)
            if (layerHost == null) {
                GlassLog.w("no FrameLayout ancestor for bottom_nav; not installing")
                return false
            }
            val backdrop = Backdrop.of(bar)
            TabBar(bar, layerHost, backdrop, named).install()
            return true
        }

        private fun findLayerHost(bar: View): FrameLayout? {
            var cur = bar.parent
            while (cur is ViewGroup) {
                if (cur is FrameLayout) return cur
                cur = cur.parent
            }
            return bar.rootView?.findViewById(android.R.id.content)
        }
    }
}
