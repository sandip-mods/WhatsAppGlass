package io.github.sandip_mods.whatsappglass.app

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette as PaletteIcon
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import io.github.sandip_mods.whatsappglass.R
import io.github.sandip_mods.whatsappglass.core.Wa
import io.github.sandip_mods.whatsappglass.settings.Settings
import io.github.sandip_mods.whatsappglass.settings.WaVersion
import kotlin.concurrent.thread
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = SettingsStore.open(this)
        Settings.apply(store.activePrefs)
        PreviewPosts.load(this)
        val systemIsLight =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_YES

        setContent {
            var appearance by remember { mutableStateOf(Appearance.load(store.localPrefs)) }
            val nav = remember { NavState(initialLight = systemIsLight) }
            AppTheme(appearance) {
                StatusBarIcons()
                App(store, appearance, nav) {
                    appearance = it
                    it.save(store.localPrefs)
                }
            }
        }
    }
}

@Composable
private fun StatusBarIcons() {
    val view = LocalView.current
    val dark = LocalDarkTheme.current
    SideEffect {
        val window = (view.context as? ComponentActivity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
}

/**
 * Manages settings backed by local SharedPreferences + libxposed API 102
 * remote preferences (when bound to LSPosed / Vector).
 */
internal class SettingsStore private constructor(
    val localPrefs: SharedPreferences,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    var remotePrefs: SharedPreferences? by mutableStateOf(null)
        private set
    var moduleActive by mutableStateOf(false)
        private set
    var frameworkName by mutableStateOf<String?>(null)
        private set

    val activePrefs: SharedPreferences
        get() = remotePrefs ?: localPrefs

    fun putBoolean(key: String, value: Boolean) {
        localPrefs.edit().putBoolean(key, value).apply()
        remotePrefs?.edit()?.putBoolean(key, value)?.apply()
    }

    fun putFloat(key: String, value: Float) {
        localPrefs.edit().putFloat(key, value).apply()
        remotePrefs?.edit()?.putFloat(key, value)?.apply()
    }

    fun removeAllGlassKeys() {
        val le = localPrefs.edit()
        val re = remotePrefs?.edit()
        for (s in Settings.all) {
            le.remove(s.key)
            re?.remove(s.key)
        }
        le.apply()
        re?.apply()
    }

    fun removeKey(key: String) {
        localPrefs.edit().remove(key).apply()
        remotePrefs?.edit()?.remove(key)?.apply()
    }

    private fun attachRemote(service: XposedService) {
        val remote = service.getRemotePreferences(Settings.PREFS_NAME)
        val shortVer = service.frameworkVersion.substringBefore(' ')
        val fw = "${service.frameworkName} $shortVer"
        val scope = runCatching { service.scope }.getOrDefault(emptyList())
        mainHandler.post {
            remotePrefs = remote
            frameworkName = fw
            moduleActive = scope.isEmpty() || Wa.PACKAGES.any { it in scope }
            syncBidirectional(remote)
            Settings.apply(activePrefs)
        }
    }

    private fun syncBidirectional(remote: SharedPreferences) {
        val remoteMap = remote.all
        if (remoteMap.isNotEmpty()) {
            val le = localPrefs.edit()
            for (s in Settings.all) {
                when (s) {
                    is Settings.Bool -> (remoteMap[s.key] as? Boolean)?.let { le.putBoolean(s.key, it) }
                    is Settings.Number -> (remoteMap[s.key] as? Float)?.let { le.putFloat(s.key, it) }
                }
            }
            le.apply()
        } else if (localPrefs.all.isNotEmpty()) {
            val re = remote.edit()
            val localMap = localPrefs.all
            for (s in Settings.all) {
                when (s) {
                    is Settings.Bool -> (localMap[s.key] as? Boolean)?.let { re.putBoolean(s.key, it) }
                    is Settings.Number -> (localMap[s.key] as? Float)?.let { re.putFloat(s.key, it) }
                }
            }
            re.apply()
        }
    }

    companion object {
        private var registered = false
        @Volatile
        private var currentStore: SettingsStore? = null

        fun open(context: Context): SettingsStore {
            val local = context.applicationContext.getSharedPreferences(Settings.PREFS_NAME, Context.MODE_PRIVATE)
            val store = currentStore ?: SettingsStore(local).also { currentStore = it }
            if (!registered) {
                registered = true
                XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
                    override fun onServiceBind(service: XposedService) {
                        currentStore?.attachRemote(service)
                    }

                    override fun onServiceDied(service: XposedService) {
                        store.mainHandler.post {
                            store.moduleActive = false
                            store.remotePrefs = null
                        }
                    }
                })
            }
            return store
        }
    }
}

private sealed interface Screen {
    data object Home : Screen
    data object Customize : Screen
    data object About : Screen
    data class Section(val section: Settings.Section) : Screen
}

private val Settings.Section.description: String
    get() = when (this) {
        Settings.Section.FEATURES -> "Turn each effect on or off"
        Settings.Section.CAPSULE -> "Size, blur, tint and lens of the glass"
        Settings.Section.PILL -> "The selection pill and how it moves"
        Settings.Section.TOUCH -> "Press, glow and stretch"
        Settings.Section.SCROLL -> "Shrinking while you scroll"
        Settings.Section.TABLET -> "The side rail on tablets"
    }

private val Settings.Section.icon: ImageVector
    get() = when (this) {
        Settings.Section.FEATURES -> Icons.Rounded.ToggleOn
        Settings.Section.CAPSULE -> Icons.Rounded.BlurOn
        Settings.Section.PILL -> Icons.Rounded.Toll
        Settings.Section.TOUCH -> Icons.Rounded.TouchApp
        Settings.Section.SCROLL -> Icons.Rounded.SwipeVertical
        Settings.Section.TABLET -> Icons.Rounded.TabletAndroid
    }

private val Settings.Section.hasPreview: Boolean
    get() = this == Settings.Section.CAPSULE || this == Settings.Section.PILL ||
        this == Settings.Section.TOUCH || this == Settings.Section.SCROLL

private class NavState(initialLight: Boolean) {
    var screen by mutableStateOf<Screen>(Screen.Home)
    var generation by mutableIntStateOf(0)
    var lightPreview by mutableStateOf(initialLight)
}

@Composable
private fun App(store: SettingsStore, appearance: Appearance, nav: NavState, onAppearance: (Appearance) -> Unit) {
    var screen by nav::screen
    var generation by nav::generation
    var lightPreview by nav::lightPreview

    if (screen != Screen.Home) BackHandler { screen = Screen.Home }
    val material = LocalUiStyle.current == UiStyle.MATERIAL
    val slide: FiniteAnimationSpec<IntOffset> =
        if (material) MaterialTheme.motionScheme.defaultSpatialSpec() else tween(280)
    val fade: FiniteAnimationSpec<Float> =
        if (material) MaterialTheme.motionScheme.defaultEffectsSpec() else tween(200)
    AnimatedContent(
        targetState = screen,
        transitionSpec = {
            val dir = if (targetState != Screen.Home) 1 else -1
            (slideInHorizontally(slide) { w -> dir * w / 4 } + fadeIn(fade)) togetherWith
                (slideOutHorizontally(slide) { w -> -dir * w / 4 } + fadeOut(fade))
        },
        label = "screen",
    ) { target ->
        when (val s = target) {
            Screen.Home -> HomeScreen(
                store,
                onOpen = { screen = it },
                onResetAll = { generation++ },
            )
            Screen.Customize -> CustomizeScreen(appearance, onAppearance, onBack = { screen = Screen.Home })
            Screen.About -> AboutScreen(onBack = { screen = Screen.Home })
            is Screen.Section -> SectionScreen(
                store,
                s.section,
                generation,
                lightPreview = lightPreview,
                onLightChange = { lightPreview = it },
                onBack = { screen = Screen.Home },
            )
        }
    }
}

@Composable
private fun HomeScreen(store: SettingsStore, onOpen: (Screen) -> Unit, onResetAll: () -> Unit) {
    val context = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    AppScaffold(
        title = "WhatsApp Glass",
        subtitle = "Liquid glass for WhatsApp",
        brand = painterResource(R.drawable.whatsappglass_logo),
        fab = { RestartFab() },
    ) {
        item(key = "status") { StatusCard(store.moduleActive, store.frameworkName) }
        group("Glass", key = "sections") {
            Settings.Section.entries.forEach { s ->
                row {
                    ArrowRow(s.title, s.description, icon = s.icon, iconShape = MaterialShapes.Cookie6Sided.toShape()) {
                        onOpen(Screen.Section(s))
                    }
                }
            }
        }
        group("App", key = "app") {
            row {
                ArrowRow("Customize", "Style, theme, colors and palette", icon = Icons.Rounded.PaletteIcon, iconShape = MaterialShapes.Cookie6Sided.toShape()) {
                    onOpen(Screen.Customize)
                }
            }
            row {
                ArrowRow("Reset glass settings", "Back to the factory values", icon = Icons.Rounded.RestartAlt, iconShape = MaterialShapes.Cookie6Sided.toShape()) {
                    confirmReset = true
                }
            }
            row {
                ArrowRow("About", "WhatsApp Glass and credits", icon = Icons.Rounded.Info, iconShape = MaterialShapes.Cookie6Sided.toShape()) {
                    onOpen(Screen.About)
                }
            }
        }
    }
    AppDialog(
        show = confirmReset,
        title = "Reset glass settings?",
        message = "Every capsule, pill, touch and scrolling value goes back to its factory default. " +
            "Your Customize choices are kept.",
        confirmText = "Reset",
        dismissText = "Cancel",
        destructive = true,
        onConfirm = {
            confirmReset = false
            store.removeAllGlassKeys()
            Settings.resetFields()
            onResetAll()
            Toast.makeText(context, "Defaults restored", Toast.LENGTH_SHORT).show()
        },
        onDismiss = { confirmReset = false },
        header = { Icon(Icons.Rounded.RestartAlt) },
    )
}

@Composable
private fun CustomizeScreen(appearance: Appearance, onChange: (Appearance) -> Unit, onBack: () -> Unit) {
    AppScaffold(title = "Customize", subtitle = "Make this app yours", onBack = onBack) {
        group("Interface", key = "style") {
            row {
                DropdownRow(
                    "Style",
                    "How this app looks",
                    items = UiStyle.entries.map { it.title },
                    selected = appearance.style.ordinal,
                ) { onChange(appearance.copy(style = UiStyle.entries[it])) }
            }
            row {
                DropdownRow(
                    "Theme",
                    null,
                    items = ColorMode.entries.map { it.title },
                    selected = appearance.colorMode.ordinal,
                ) { onChange(appearance.copy(colorMode = ColorMode.entries[it])) }
            }
        }
        val picked = appearance.keyColor != 0
        group("Color", key = "color") {
            row {
                SwitchRow(
                    "Wallpaper colors",
                    if (picked) "Off while a key color is picked (tap A to go back to automatic)."
                    else "Material You (Monet): the system picks the colors from your wallpaper.",
                    checked = appearance.monet && !picked,
                    enabled = !picked,
                ) { onChange(appearance.copy(monet = it)) }
            }
            row {
                Column {
                    BodyText(
                        "Key color",
                        color = Palette.summary,
                        modifier = Modifier.padding(start = 16.dp, top = 12.dp),
                    )
                    ColorSwatches(appearance.keyColor) { onChange(appearance.copy(keyColor = it)) }
                }
            }
            row {
                DropdownRow(
                    "Palette style",
                    if (picked) "How the colors are derived from the key color" else "Pick a key color to use it",
                    items = PaletteStyle.entries.map { it.title },
                    selected = appearance.palette.ordinal,
                    enabled = picked,
                ) { onChange(appearance.copy(palette = PaletteStyle.entries[it])) }
            }
        }
        group(null, key = "note") {
            row {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, tint = Palette.summary)
                    Spacer(Modifier.width(12.dp))
                    BodyText(
                        "These options only change this app. The glass in WhatsApp follows WhatsApp's own theme.",
                        color = Palette.summary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionScreen(
    store: SettingsStore,
    section: Settings.Section,
    generation: Int,
    lightPreview: Boolean,
    onLightChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val settings = remember(section) { Settings.all.filter { it.section == section } }
    AppScaffold(
        title = section.title,
        subtitle = section.description,
        onBack = onBack,
        fab = { RestartFab() },
        header = if (section.hasPreview) {
            {
                Column(Modifier.padding(bottom = 8.dp)) {
                    Preview(
                        demoCompact = section == Settings.Section.SCROLL,
                        light = lightPreview,
                        modifier = Modifier.padding(horizontal = 16.dp).height(208.dp),
                    )
                    PreviewControls(lightPreview, onLightChange)
                }
            }
        } else {
            null
        },
    ) {
        group(null, key = "$section-$generation") {
            settings.forEach { setting ->
                row {
                    when (setting) {
                        is Settings.Bool -> BoolSetting(store, setting)
                        is Settings.Number -> NumberSetting(store, setting)
                    }
                }
            }
        }
    }
}

@Composable
private fun Preview(demoCompact: Boolean, light: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { PreviewBarView(it) },
            update = {
                it.demoCompact = demoCompact
                if (it.light != light) it.light = light
            },
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .clip(RoundedCornerShape(24.dp)),
        )
    }
}

@Composable
private fun RestartFab() {
    val context = LocalContext.current
    Fab("Restart WhatsApp", Icons.Rounded.RestartAlt) { restartWhatsApp(context) }
}

@Composable
private fun BoolSetting(store: SettingsStore, setting: Settings.Bool) {
    var checked by remember { mutableStateOf(store.activePrefs.getBoolean(setting.key, setting.default)) }
    SwitchRow(setting.title, summary(setting), checked) {
        checked = it
        setting.field.set(it)
        Settings.touch()
        store.putBoolean(setting.key, it)
    }
}

@Composable
private fun NumberSetting(store: SettingsStore, setting: Settings.Number) {
    var value by remember { mutableFloatStateOf(store.activePrefs.getFloat(setting.key, setting.default)) }
    fun live(v: Float) {
        value = v
        setting.field.set(v)
        Settings.touch()
    }
    SliderRow(
        title = setting.title,
        summary = summary(setting),
        value = value,
        range = setting.min..setting.max,
        valueText = format(value, setting.unit),
        canReset = value != setting.default,
        onChange = ::live,
        onFinished = { store.putFloat(setting.key, value) },
        onReset = {
            live(setting.default)
            store.removeKey(setting.key)
        },
    )
}

private fun summary(setting: Settings.Setting): String? =
    listOfNotNull(setting.summary, if (setting.needsRestart) "Restart WhatsApp to apply." else null)
        .joinToString(" ")
        .ifEmpty { null }

private fun format(value: Float, unit: String): String = when (unit) {
    "%" -> (value * 100).let { pct ->
        if (kotlin.math.abs(pct - pct.roundToInt()) < 0.05f) "${pct.roundToInt()} %" else "%.1f %%".format(pct)
    }
    "dp" -> if (value % 1f == 0f) "${value.toInt()} dp" else "%.1f dp".format(value)
    "×" -> "%.2f×".format(value)
    else -> "%.2f".format(value)
}

private fun restartWhatsApp(context: Context) {
    thread {
        val targets = WaVersion.installedAll(context).map { it.packageName }.ifEmpty { Wa.PACKAGES }
        val cmd = targets.joinToString("; ") { "am force-stop $it" }
        val ok = try {
            Runtime.getRuntime().exec(arrayOf("su", "-c", cmd)).waitFor() == 0
        } catch (_: Throwable) {
            false
        }
        Handler(context.mainLooper).post {
            Toast.makeText(
                context,
                if (ok) "WhatsApp closed. Open it again to apply." else "Couldn't close WhatsApp (root denied?)",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
}

@Composable
private fun PreviewControls(light: Boolean, onLightChange: (Boolean) -> Unit) {
    Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
        SegmentedRow(listOf("Dark", "Light"), if (light) 1 else 0, { onLightChange(it == 1) })
    }
}
