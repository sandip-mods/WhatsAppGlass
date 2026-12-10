package io.github.sandip_mods.whatsappglass.settings

import android.content.SharedPreferences
import io.github.libxposed.api.XposedModule
import io.github.sandip_mods.whatsappglass.core.GlassLog

/**
 * The app's settings, read from WhatsApp's process via libxposed API 102
 * remote SharedPreferences.
 */
internal object ModulePrefs {

    private var module: XposedModule? = null
    private var prefs: SharedPreferences? = null
    private var lastSnapshot: Map<String, Any?>? = null

    fun init(xposedModule: XposedModule) {
        if (module === xposedModule && prefs != null) return
        module = xposedModule
        prefs = try {
            xposedModule.getRemotePreferences(Settings.PREFS_NAME)
        } catch (t: Throwable) {
            GlassLog.w("remote preferences unavailable; using defaults", t)
            null
        }
    }

    fun load() {
        val p = prefs ?: run {
            GlassLog.w("settings not initialized; using defaults")
            return
        }
        val snapshot = safeAll(p) ?: return
        lastSnapshot = snapshot
        Settings.apply(p)
        GlassLog.i("settings loaded (${snapshot.size} saved)")
    }

    fun reloadIfChanged() {
        val p = prefs ?: return
        val snapshot = safeAll(p) ?: return
        if (snapshot == lastSnapshot) return
        lastSnapshot = snapshot
        Settings.apply(p)
        GlassLog.i("settings reloaded (${snapshot.size} saved)")
    }

    private fun safeAll(p: SharedPreferences): Map<String, Any?>? = try {
        HashMap(p.all)
    } catch (t: Throwable) {
        GlassLog.w("failed reading remote preferences", t)
        null
    }
}
