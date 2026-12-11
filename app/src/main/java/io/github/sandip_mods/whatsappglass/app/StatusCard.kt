package io.github.sandip_mods.whatsappglass.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sandip_mods.whatsappglass.BuildConfig
import io.github.sandip_mods.whatsappglass.core.Wa
import io.github.sandip_mods.whatsappglass.settings.WaVersion
import androidx.compose.material3.Text as M3Text
import top.yukonga.miuix.kmp.basic.Text as MiuixText

/**
 * Status card matching KernelSU / InstaGlass "Working" card.
 * Uses [SettingsStore.serviceConnected] & [SettingsStore.inScope] from libxposed service API 102.
 */
@Composable
internal fun StatusCard(active: Boolean, frameworkName: String?) {
    val context = LocalContext.current
    val installed = remember { WaVersion.installedAll(context) }
    val version = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
    val openWhatsApp: () -> Unit = {
        val targetPkg = installed.firstOrNull()?.packageName ?: Wa.PACKAGE
        context.packageManager.getLaunchIntentForPackage(targetPkg)?.let(context::startActivity)
    }
    val miuix = LocalUiStyle.current == UiStyle.MIUIX
    val shape = RoundedCornerShape(if (miuix) 16.dp else 24.dp)
    val card = Modifier
        .padding(horizontal = if (miuix) 12.dp else 16.dp)
        .padding(bottom = 12.dp)
        .fillMaxWidth()
        .clip(shape)
    val click = Modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = openWhatsApp,
    )
    if (!active) {
        NotActiveCard(card)
        return
    }
    val waSummary = installed.joinToString(" · ") {
        val shortLabel = if (it.packageName == Wa.PACKAGE_BUSINESS) "W4B" else "WhatsApp"
        "$shortLabel ${it.name}"
    }.ifEmpty { null }
    Column {
        WorkingCard(card.then(click), version, waSummary, frameworkName)
        if (installed.isEmpty()) {
            Box(Modifier.padding(horizontal = if (miuix) 24.dp else 28.dp).padding(bottom = 12.dp)) {
                CardText(
                    "Neither WhatsApp (com.whatsapp) nor WhatsApp Business (com.whatsapp.w4b) is installed.",
                    13.sp,
                    FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun WorkingCard(modifier: Modifier, version: String, waVersion: String?, frameworkName: String?) {
    val dark = LocalDarkTheme.current
    val dynamic = LocalDynamicColor.current
    val container = when {
        dynamic -> Palette.container
        dark -> Color(0xFF1A3825)
        else -> Color(0xFFDFFAE4)
    }
    Box(modifier.height(116.dp).background(container)) {
        Box(
            modifier = Modifier.fillMaxSize().offset(27.dp, 31.dp),
            contentAlignment = Alignment.BottomEnd,
        ) {
            Icon(
                Icons.Rounded.CheckCircle,
                tint = if (dynamic) Palette.primary.copy(alpha = 0.8f) else Color(0xFF36D167),
                modifier = Modifier.size(110.dp),
            )
        }
        val subtitleBottom = buildString {
            if (!waVersion.isNullOrBlank()) append(waVersion)
            if (!frameworkName.isNullOrBlank()) {
                if (isNotEmpty()) append(" · ")
                append(frameworkName)
            }
        }
        if (subtitleBottom.isNotEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(16.dp, 10.dp),
                contentAlignment = Alignment.BottomStart,
            ) {
                CardText(subtitleBottom, 14.sp, FontWeight.Medium)
            }
        }
        Box(
            modifier = Modifier.fillMaxSize().padding(16.dp, 14.dp),
            contentAlignment = Alignment.TopStart,
        ) {
            Column {
                CardText("Module enabled", 22.sp, FontWeight.SemiBold)
                Spacer(Modifier.height(1.dp))
                CardText("Version: $version", 15.sp, FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun NotActiveCard(modifier: Modifier) {
    Row(
        modifier.background(Palette.error).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Warning)
        Spacer(Modifier.width(12.dp))
        Column {
            CardText("Not activated", 18.sp, FontWeight.SemiBold)
            CardText(
                "Enable WhatsApp Glass in LSPosed / Vector and tick WhatsApp or WhatsApp Business in its scope. " +
                    "Ensure WhatsApp Glass is excluded from root/denylist hiding so settings sync.",
                14.sp,
                FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun CardText(text: String, size: TextUnit, weight: FontWeight) {
    val color = Palette.onSurface
    if (LocalUiStyle.current == UiStyle.MIUIX) {
        MiuixText(text, fontSize = size, fontWeight = weight, color = color)
    } else {
        M3Text(text, fontSize = size, fontWeight = weight, color = color)
    }
}
