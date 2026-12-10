package io.github.sandip_mods.whatsappglass.core

/**
 * Switches you can flip from a computer, without reinstalling:
 *
 *   adb shell setprop debug.waglass.off 1     # no hooks at all (on the next WhatsApp start)
 *   adb shell setprop debug.waglass.dump 1    # dumps the view tree on every onResume
 *   adb shell setprop debug.waglass.tablet 1  # treats the bar as if it were a tablet's
 *   adb shell setprop debug.waglass.trace 1   # logs every animation (on the next WhatsApp start)
 *
 * `debug.*` properties can be written by the shell user without root and
 * read by any app.
 */
internal object Debug {

    private val getProp by lazy {
        Class.forName("android.os.SystemProperties").getMethod("get", String::class.java, String::class.java)
    }

    val isOff: Boolean get() = flag("debug.waglass.off")
    val dump: Boolean get() = flag("debug.waglass.dump")
    val forceTablet: Boolean get() = flag("debug.waglass.tablet")

    /** Read once: [GlassLog.trace] runs on every animation. */
    val trace: Boolean by lazy { flag("debug.waglass.trace") }

    private fun flag(prop: String): Boolean = try {
        getProp.invoke(null, prop, "0") == "1"
    } catch (_: Throwable) {
        false
    }
}
