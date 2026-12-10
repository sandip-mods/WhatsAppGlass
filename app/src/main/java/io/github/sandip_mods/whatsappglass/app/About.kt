package io.github.sandip_mods.whatsappglass.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sandip_mods.whatsappglass.BuildConfig
import io.github.sandip_mods.whatsappglass.R
import kotlinx.coroutines.launch
import androidx.compose.material3.Text as M3Text
import top.yukonga.miuix.kmp.basic.Text as MiuixText

private const val SECRET_TAPS = 7

@Composable
internal fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    AppScaffold(title = "About", subtitle = "WhatsApp Glass & credits", onBack = onBack) {
        item(key = "hero") { Hero() }
        group("Project", key = "dev") {
            row {
                ArrowRow(
                    "Sandip Sah (@sandip_mods)",
                    "WhatsApp fork & API 102 adaptation",
                    icon = Icons.Rounded.Person,
                    iconShape = MaterialShapes.Cookie6Sided.toShape(),
                ) {
                    openUrl(context, "https://github.com/sandip-mods")
                }
            }
        }
        group("About", key = "about") {
            row {
                BodyText(
                    "WhatsApp Glass turns WhatsApp's bottom bar and tablet side rail into a " +
                        "floating liquid glass capsule: live backdrop blur, AGSL edge refraction, " +
                        "spring-driven pill physics, touch glow, and shrink-on-scroll.\n\n" +
                        "Built purely on system view hooks with zero account, network, or data modification.",
                    color = Palette.summary,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        group("Built with & Credits", key = "credits") {
            row {
                ArrowRow(
                    "InstaGlass (maciasdav)",
                    "Original iOS-26 glass capsule, pill motion & app architecture (MIT)",
                    icon = Icons.Rounded.Code,
                    iconShape = MaterialShapes.Cookie6Sided.toShape(),
                ) {
                    openUrl(context, "https://github.com/maciasdav/InstaGlass")
                }
            }
            row {
                ArrowRow(
                    "Kyant0/backdrop",
                    "AGSL refraction & dispersion shaders (Apache 2.0)",
                    icon = Icons.Rounded.BlurOn,
                    iconShape = MaterialShapes.Cookie6Sided.toShape(),
                ) {
                    openUrl(context, "https://github.com/Kyant0/backdrop")
                }
            }
            row {
                ArrowRow(
                    "Miuix",
                    "HyperOS-style components, by YuKongA",
                    icon = Icons.Rounded.Extension,
                    iconShape = MaterialShapes.Cookie6Sided.toShape(),
                ) {
                    openUrl(context, "https://github.com/compose-miuix-ui/miuix")
                }
            }
            row {
                ArrowRow(
                    "KernelSU & Vector / LSPosed",
                    "Visual styling inspiration & libxposed API 102 runtime",
                    icon = Icons.Rounded.AutoAwesome,
                    iconShape = MaterialShapes.Cookie6Sided.toShape(),
                ) {
                    openUrl(context, "https://github.com/tiann/KernelSU")
                }
            }
            row {
                ArrowRow(
                    "Scope",
                    "Designed cleanly for official WhatsApp (com.whatsapp)",
                    icon = Icons.Rounded.Shield,
                    iconShape = MaterialShapes.Cookie6Sided.toShape(),
                ) {}
            }
        }
    }
}

@Composable
private fun Hero() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val spin = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }
    var taps by remember { mutableIntStateOf(0) }
    val miuix = LocalUiStyle.current == UiStyle.MIUIX
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painterResource(R.drawable.whatsappglass_logo),
            contentDescription = "WhatsApp Glass",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(112.dp)
                .graphicsLayer {
                    rotationZ = spin.value
                    scaleX = pop.value
                    scaleY = pop.value
                }
                .clip(RoundedCornerShape(30.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    taps++
                    scope.launch {
                        pop.snapTo(0.9f)
                        pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                    }
                    if (taps == SECRET_TAPS) {
                        taps = 0
                        scope.launch {
                            spin.animateTo(spin.value + 720f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessVeryLow))
                        }
                        Toast.makeText(context, "Liquid glass calibrated for WhatsApp.", Toast.LENGTH_SHORT).show()
                    }
                },
        )
        Spacer(Modifier.height(16.dp))
        if (miuix) {
            MiuixText("WhatsApp Glass", fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            MiuixText(
                "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                color = Palette.summary,
            )
        } else {
            M3Text("WhatsApp Glass", fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            M3Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", color = Palette.summary)
        }
        Spacer(Modifier.height(6.dp))
        BodyText(
            "iOS 26 liquid glass inside WhatsApp.",
            color = Palette.summary,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}
