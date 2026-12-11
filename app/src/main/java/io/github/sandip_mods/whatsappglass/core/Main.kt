package io.github.sandip_mods.whatsappglass.core

import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.HotReloadedParam
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import io.github.sandip_mods.whatsappglass.bar.WindowWatcher
import io.github.sandip_mods.whatsappglass.settings.GlassParams
import io.github.sandip_mods.whatsappglass.settings.ModulePrefs

/** Entry point for LSPosed / Vector (libxposed API 102). */
class Main : XposedModule() {

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        instance = this
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (!param.isFirstPackage || param.packageName !in Wa.PACKAGES) return
        Wa.activePackage = param.packageName
        if (Debug.isOff) {
            GlassLog.i("disabled by debug.waglass.off")
            return
        }
        ModulePrefs.init(this)
        ModulePrefs.load()
        WindowWatcher.enabled = GlassParams.ENABLED
        Hooks.installBase()
    }

    override fun onHotReloaded(param: HotReloadedParam) {
        if (param.processName !in Wa.PACKAGES) return
        Wa.activePackage = param.processName
        instance = this
        ModulePrefs.init(this)
        ModulePrefs.reloadIfChanged()
        WindowWatcher.enabled = GlassParams.ENABLED
        Hooks.rehook(param.oldHookHandles)
    }

    companion object {
        internal lateinit var instance: XposedModule
            private set
    }
}
