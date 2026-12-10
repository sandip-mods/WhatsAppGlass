package io.github.sandip_mods.whatsappglass.glass

import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.View

/**
 * WhatsApp's current theme (light or dark), to pick the capsule's veil and
 * the pill's fill.
 *
 * Walks ancestors up to the content root while intentionally skipping the
 * window's DecorView (MIUI / Android 16 often leaves #FF000000 on DecorView
 * even in light mode).
 */
internal object Theme {

    fun backgroundColor(view: View): Int {
        val decor = view.rootView
        var cur: View? = view.parent as? View
        while (cur != null && cur !== decor) {
            (cur.background as? ColorDrawable)?.color
                ?.takeIf { Color.alpha(it) == 255 }
                ?.let { return it }
            cur = cur.parent as? View
        }
        return if (isNight(view)) Color.BLACK else Color.WHITE
    }

    fun isNight(view: View): Boolean =
        view.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    fun isDark(color: Int): Boolean = Color.luminance(color) <= 0.5f

    /** Pill fill: white translucent frost on dark theme, dark slate frost on light theme. */
    fun pillFill(themeColor: Int, darkAlpha: Float, lightAlpha: Float): Int {
        val light = !isDark(themeColor)
        val base = if (light) Color.BLACK else Color.WHITE
        val alpha = ((if (light) lightAlpha else darkAlpha) * 255).toInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(base), Color.green(base), Color.blue(base))
    }
}
