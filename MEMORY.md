# WhatsApp Glass — Project Memory

## Identity & Scope
- **Package / Application ID:** `io.github.sandip_mods.whatsappglass` (`1.0.2`, versionCode `102`)
- **Target App:** Official WhatsApp (`com.whatsapp`, verified on `2.26.47.82`, versionCode `264708200`) & WhatsApp Business (`com.whatsapp.w4b`, verified on `2.26.48.77`, versionCode `264807703`)
- **Framework:** `io.github.libxposed:api:102.0.0` + `io.github.libxposed:service:102.0.0` (Vector 2.2 / LSPosed API 102, `META-INF/xposed/{module.prop,java_init.list,scope.list}`)
- **Architecture:** Clean fork of `maciasdav/InstaGlass` (`4aea20d`, v1.0.5) adapted natively to WhatsApp's view hierarchy, dual Miuix / Material 3 Expressive companion app, AGSL glass shaders (`Kyant0/backdrop`), `RenderThread` pre-baked spring curves (`PropertyPlayer` / `Track` / `Spring`), and live remote preferences (`ModulePrefs`).

## Module Architecture (`io.github.sandip_mods.whatsappglass`)
- **`core/`**
  - `Main.kt`: `XposedModule` entry (`onModuleLoaded`, `onPackageReady`, `onHotReloaded`), loads `ModulePrefs`, installs system hooks (`Activity`, `View.onScrollChanged`, lazy layout guard).
  - `Hooks.kt`: Hooks `Activity.onCreate`, `Activity.onResume`, `View.onScrollChanged`, and on-demand `View.setLayoutParams` / `ViewGroup.measureChildWithMargins` using `ExceptionMode.PROTECTIVE`.
  - `Wa.kt`: Verified WhatsApp IDs + runtime `getIdentifier` fallback (`bottom_nav`, `bottom_nav_container`, `bottom_nav_divider`, `nav_phoenix_rounded_background_container`, `nav_rail`, `navigation_bar_item_active_indicator_view`, `navigation_bar_item_icon_container`, `navigation_bar_item_labels_group`), plus `originIn`, `rectIn`, `selectedIndex`, `contentBounds`, and `findFabs`.
  - `Debug.kt`, `Log.kt`, `ViewDumper.kt`: `debug.waglass.*` flags, `waglass` logcat tag, `waglass` external dump directory.
- **`glass/`**
  - `CapsuleDrawable.kt`: Captures backdrop `RenderNode`s using `Backdrop.origin()` offset, applies blur + saturation + AGSL `REFRACTION_DISPERSION`, theme tint veil, touch glow, rim edge/highlight.
  - `Theme.kt`: Walks view ancestors up to (excluding) `DecorView` so MIUI dark decor backgrounds never override WhatsApp Light mode (`#FFFFFFFF`).
  - `GlassRim.kt` & `Shaders.kt`: Edge stroke adapts cleanly (`Color.WHITE` in dark theme, `#1E293B` slate in light theme) + directional specular `HIGHLIGHT`.
- **`pill/`**
  - `PillGeometry.kt`: Measures `Wa.contentBounds` per tab and computes `widthFactorAt(pos)` so wider WhatsApp labels (`Updates`, `Communities`) fit comfortably inside the rounded pill without truncation or clipping.
  - `PillMotion.kt`, `PillView.kt`, `PillHost.kt`, `PillFollower.kt`: Pre-baked spring travel/lift/squash on `RenderThread` (`PropertyPlayer`), `0.42f` corner factor, rest-bounds synchronization.
- **`bar/`**
  - `BarLayout.kt` (`Backdrop`, `WaCapsuleLayout`, `PlainLayout`): Applies negative top margin once using `baseBarHeight` (avoiding `WRAP_CONTENT` padding growth loops), strips divider/background chrome, fades labels and centers icons on compact scroll, and lifts `fab`, `fabText`, `extended_mini_fab` by a uniform `maxLift` delta so stacked FABs stay cleanly separated above the capsule.
  - `TabBar.kt`, `RailGlass.kt`, `DragLayer.kt`, `BarTransform.kt`, `LayoutGuard.kt`, `ScrollBus.kt`, `TabBackgrounds.kt`, `WindowWatcher.kt`.
- **`settings/` & `app/`**
  - `GlassParams.kt`, `Settings.kt`, `ModulePrefs.kt`, `WaVersion.kt`: Remote preferences sync via `XposedInterface.getRemotePreferences("settings")` & `XposedServiceHelper.registerListener`.
  - `MainActivity.kt`, `StatusCard.kt`, `About.kt`, `PreviewBarView.kt`, `PreviewPosts.kt`, `Appearance.kt`, `Theme.kt`, `Ui.kt`: Live interactive 5-tab WhatsApp glass preview over real photography (`feed_*.jpg`) and custom WhatsApp Glass emblem (`whatsappglass_logo.png`).

## Verified Checks (`2026-12-10`)
- Gradle `:app:assembleDebug` built cleanly (`BUILD SUCCESSFUL`).
- Installed and verified on `711f6ae8` (`25053PC47I`, Vector 2.2 API 102, WhatsApp `2.26.47.82`): live capsule preview, remote preferences (`settings loaded`), all WhatsApp tabs (`Chats`, `Updates`, `Communities`, `Calls`, `You`), compact scroll shrink, and both Dark & Light modes (`#ff000000` / `#ffffffff`) verified with `0` crashes in `logcat -s waglass`.
