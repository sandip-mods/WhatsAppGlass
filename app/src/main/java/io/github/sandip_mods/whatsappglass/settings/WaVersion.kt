package io.github.sandip_mods.whatsappglass.settings

import android.content.Context
import android.content.pm.PackageManager
import io.github.sandip_mods.whatsappglass.core.Wa

/** Installed WhatsApp / WhatsApp Business metadata for the companion app status card. */
internal object WaVersion {

    data class Info(val packageName: String, val label: String, val name: String, val code: Long)

    const val TESTED_NAME = "2.26.47.82"
    const val TESTED_CODE = 264708200L

    fun installedAll(context: Context): List<Info> = listOf(
        Wa.PACKAGE to "WhatsApp",
        Wa.PACKAGE_BUSINESS to "WhatsApp Business",
    ).mapNotNull { (pkgName, label) ->
        try {
            val pkg = context.packageManager.getPackageInfo(
                pkgName,
                PackageManager.PackageInfoFlags.of(0),
            )
            Info(pkgName, label, pkg.versionName ?: "?", pkg.longVersionCode)
        } catch (_: Throwable) {
            null
        }
    }

    fun installed(context: Context): Info? = installedAll(context).firstOrNull()
}
