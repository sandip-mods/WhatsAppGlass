package io.github.sandip_mods.whatsappglass.bar

import android.graphics.drawable.Drawable
import android.view.View
import io.github.sandip_mods.whatsappglass.core.GlassLog
import io.github.sandip_mods.whatsappglass.core.Wa

/**
 * Removes WhatsApp's native selected tab indicator and ripple background while
 * the glass pill is active, and restores them on teardown.
 */
internal class TabBackgrounds(private val tabs: List<View>) {
    private val savedBg = HashMap<View, Drawable>()
    private val hiddenIndicators = HashSet<View>()

    fun hide() {
        for (tab in tabs) {
            tab.background?.let { bg ->
                if (tab !in savedBg) {
                    GlassLog.i("removing the background of ${Wa.nameOf(tab)} (${bg.javaClass.simpleName})")
                }
                savedBg[tab] = bg
                tab.background = null
            }
            Wa.activeIndicator(tab)?.let { ind ->
                if (ind.alpha != 0f) {
                    ind.alpha = 0f
                    hiddenIndicators += ind
                }
            }
        }
    }

    fun restore() {
        for ((tab, bg) in savedBg) if (tab.background == null) tab.background = bg
        savedBg.clear()
        for (ind in hiddenIndicators) ind.alpha = 1f
        hiddenIndicators.clear()
    }
}
