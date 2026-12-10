package io.github.sandip_mods.whatsappglass.core

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedInterface.HookHandle
import io.github.libxposed.api.XposedInterface.Hooker
import io.github.sandip_mods.whatsappglass.bar.LayoutGuard
import io.github.sandip_mods.whatsappglass.bar.ScrollBus
import io.github.sandip_mods.whatsappglass.bar.WindowWatcher
import io.github.sandip_mods.whatsappglass.settings.ModulePrefs
import java.lang.reflect.Executable

/**
 * The module's hooks via libxposed API 102. They target system classes
 * (Activity, View, ViewGroup), never WhatsApp's obfuscated classes.
 */
internal object Hooks {

    private var active = false
    private var layoutHooked = false
    private val hookers = LinkedHashMap<String, Hooker>()

    fun installBase() {
        active = true
        safe("Activity hooks") { hookActivity() }
        safe("scroll hook") { hookScroll() }
    }

    fun rehook(oldHandles: List<HookHandle>) {
        active = true
        for (handle in oldHandles) {
            val id = handle.id ?: continue
            val hooker = hookers[id] ?: continue
            try {
                handle.replaceHook(hooker)
            } catch (t: Throwable) {
                GlassLog.w("hot-reload replace failed for $id", t)
            }
        }
    }

    /** For [LayoutGuard], installed on demand the first time a rule is registered. */
    fun ensureLayoutHooks() {
        if (!active || layoutHooked) return
        layoutHooked = true
        safe("layout hooks") {
            hookMethod(
                View::class.java.getDeclaredMethod("setLayoutParams", ViewGroup.LayoutParams::class.java),
                "view_setLayoutParams",
                Hooker { chain ->
                    LayoutGuard.beforeSetLayoutParams(
                        chain.thisObject as View,
                        chain.getArg(0) as? ViewGroup.LayoutParams,
                    )
                    chain.proceed()
                },
            )
            val int = Int::class.javaPrimitiveType!!
            hookMethod(
                ViewGroup::class.java.getDeclaredMethod("measureChildWithMargins", View::class.java, int, int, int, int),
                "vg_measureChildWithMargins",
                Hooker { chain ->
                    (chain.getArg(0) as? View)?.let(LayoutGuard::beforeMeasureChild)
                    chain.proceed()
                },
            )
            GlassLog.i("layout hooks installed")
        }
    }

    private fun hookActivity() {
        hookMethod(
            Activity::class.java.getDeclaredMethod("onCreate", Bundle::class.java),
            "activity_onCreate",
            Hooker { chain ->
                val result = chain.proceed()
                safe("onCreate") {
                    val activity = chain.thisObject as Activity
                    GlassLog.i("onCreate: ${activity.javaClass.name}")
                    WindowWatcher.watch(activity)
                }
                result
            },
        )
        hookMethod(
            Activity::class.java.getDeclaredMethod("onResume"),
            "activity_onResume",
            Hooker { chain ->
                val result = chain.proceed()
                safe("onResume") {
                    val activity = chain.thisObject as Activity
                    safe("reloading settings") { ModulePrefs.reloadIfChanged() }
                    WindowWatcher.refreshEnabled()
                    val decor = activity.window?.decorView ?: return@safe
                    WindowWatcher.requestScan(decor)
                    if (Debug.dump) decor.postDelayed({ safe("view dump") { ViewDumper.dump(activity) } }, DUMP_DELAY_MS)
                }
                result
            },
        )
    }

    /** See [ScrollBus]. */
    private fun hookScroll() {
        val int = Int::class.javaPrimitiveType!!
        hookMethod(
            View::class.java.getDeclaredMethod("onScrollChanged", int, int, int, int),
            "view_onScrollChanged",
            Hooker { chain ->
                safe("onScrollChanged") {
                    ScrollBus.onScrollChanged(
                        chain.thisObject as View,
                        chain.getArg(1) as Int,
                        chain.getArg(3) as Int,
                    )
                }
                chain.proceed()
            },
        )
    }

    private fun hookMethod(executable: Executable, id: String, hooker: Hooker) {
        hookers[id] = hooker
        Main.instance.hook(executable)
            .setId(id)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept(hooker)
    }

    private const val DUMP_DELAY_MS = 2000L
}
