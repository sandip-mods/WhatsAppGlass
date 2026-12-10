package io.github.sandip_mods.whatsappglass.core

import android.util.Log

/** The whole module logs under this tag: `adb logcat -s waglass`. */
internal object GlassLog {
    const val TAG = "waglass"

    fun i(msg: String) = Log.i(TAG, msg)

    fun w(msg: String, t: Throwable? = null) = Log.w(TAG, msg, t)

    /** Only with `setprop debug.waglass.trace 1` (read once per WhatsApp start). */
    fun trace(msg: String) {
        if (Debug.trace) Log.d(TAG, msg)
    }
}

/**
 * Runs [block] and swallows any exception. Everything that runs inside
 * WhatsApp goes through here: a module bug ends up in logcat and never
 * reaches WhatsApp.
 */
internal inline fun safe(what: String, block: () -> Unit) {
    try {
        block()
    } catch (t: Throwable) {
        GlassLog.w("failed: $what", t)
    }
}
