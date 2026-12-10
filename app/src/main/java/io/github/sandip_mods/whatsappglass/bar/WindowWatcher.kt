package io.github.sandip_mods.whatsappglass.bar

import android.app.Activity
import android.os.Trace
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import io.github.sandip_mods.whatsappglass.core.Debug
import io.github.sandip_mods.whatsappglass.core.Wa
import io.github.sandip_mods.whatsappglass.core.safe
import io.github.sandip_mods.whatsappglass.settings.GlassParams
import java.lang.ref.WeakReference
import java.util.WeakHashMap

/**
 * Watches every WhatsApp window from Activity creation and attaches the
 * glass bar or side rail on layout changes before the first frame draws.
 */
internal object WindowWatcher {

    @Volatile
    var enabled = true

    private val watchers = WeakHashMap<View, Watcher>()

    private const val WIDE_WINDOW_DP = 600

    fun watch(activity: Activity) {
        val decor = activity.window?.decorView ?: return
        if (watchers.containsKey(decor)) return
        watchers[decor] = Watcher(decor)
    }

    fun refreshEnabled() {
        enabled = !Debug.isOff && GlassParams.ENABLED
    }

    fun requestScan(root: View) {
        watchers[root]?.let {
            it.dirty = true
            root.invalidate()
        }
    }

    private class Watcher(private val decor: View) {
        var dirty = true

        private val layoutListener = ViewTreeObserver.OnGlobalLayoutListener { dirty = true }

        private val preDraw = ViewTreeObserver.OnPreDrawListener {
            var draw = true
            if (dirty && enabled) {
                dirty = false
                safe("looking for bars") { draw = !scan() }
            }
            draw
        }

        init {
            val vto = decor.viewTreeObserver
            vto.addOnGlobalLayoutListener(layoutListener)
            vto.addOnPreDrawListener(preDraw)
            decor.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) = Unit

                override fun onViewDetachedFromWindow(v: View) {
                    safe("stopping watch") {
                        watchers.remove(decor)
                        v.viewTreeObserver.removeOnGlobalLayoutListener(layoutListener)
                        v.viewTreeObserver.removeOnPreDrawListener(preDraw)
                    }
                    v.removeOnAttachStateChangeListener(this)
                }
            })
        }

        private var bar: WeakReference<ViewGroup>? = null

        fun scan(): Boolean {
            Trace.beginSection("WhatsAppGlass:scan")
            try {
                if (GlassParams.RAIL_GLASS && decor.resources.configuration.screenWidthDp >= WIDE_WINDOW_DP) {
                    Wa.findRail(decor)?.let(RailGlass::attach)
                }
                val known = bar?.get()?.takeIf { it.isAttachedToWindow }
                if (known != null && TabBar.isInstalled(known)) return false
                val found = known ?: Wa.findBar(decor)?.also { bar = WeakReference(it) }
                return found != null && TabBar.install(found)
            } finally {
                Trace.endSection()
            }
        }
    }
}
