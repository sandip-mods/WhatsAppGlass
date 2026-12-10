# Changelog

Each `## <version>` section becomes the notes of that GitHub release.

## 1.0.1

Initial public release of **WhatsApp Glass** — an iOS 26 liquid glass module built for official WhatsApp (`com.whatsapp`, API 102 / Vector / LSPosed), forked cleanly from [InstaGlass](https://github.com/maciasdav/InstaGlass).

### Added
- **Floating Glass Capsule**: Real-time `RenderNode` backdrop capture behind `WDSBottomBar` (`bottom_nav`) and tablet `nav_rail`, with AGSL edge refraction, chromatic aberration toggle, specular rim highlight, and automatic Light / Dark theme detection.
- **Adaptive Spring Pill**: `RenderThread` pre-baked spring motion (`PropertyPlayer`) with press glow, rubber-band drag switching (`DragLayer`), and per-tab adaptive width sizing across `Chats`, `Updates`, `Communities`, `Calls`, and `You`.
- **Scroll Shrinking & FAB Lift**: Smooth shrink-on-scroll with label fade & icon centering (`BarTransform` / `WaCapsuleLayout`), plus uniform vertical clearance lifting `fab` and `extended_mini_fab` cleanly above the capsule.
- **Companion App**: Dual HyperOS Miuix & Material 3 Expressive tuning app with Material You Monet palettes, `XposedServiceHelper` API 102 remote preferences sync, and an interactive 5-tab live preview.
