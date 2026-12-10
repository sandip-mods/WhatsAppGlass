package io.github.sandip_mods.whatsappglass.settings

import android.content.Context
import android.content.pm.PackageManager
import io.github.sandip_mods.whatsappglass.core.Wa

/** Installed WhatsApp version metadata for the companion app status card. */
internal object WaVersion {

    data class Info(val name: String, val code: Long)

    const val TESTED_NAME = "2.26.47.82"
    const val TESTED_CODE = 264708200L

    fun installed(context: Context): Info? = try {
        val pkg = context.packageManager.getPackageInfo(
            Wa.PACKAGE,
            PackageManager.PackageInfoFlags.of(0),
        )
        Info(pkg.versionName ?: "?", pkg.longVersionCode)
    } catch (_: Throwable) {
        null
    }
}
