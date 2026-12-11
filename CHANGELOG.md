# Changelog

Each `## <version>` section becomes the notes of that GitHub release.

## 1.0.1

Built cleanly from the **InstaGlass** (`1.0.5`) capsule, spring engine, and companion app — rewritten and tuned natively for official WhatsApp (`com.whatsapp`, `2.26.47.82`) and WhatsApp Business (`com.whatsapp.w4b`) over `libxposed` API 102.

### Fixed
- **Top edge no longer clips at full capsule size**: Moved the bottom margin lift onto `bottom_nav_container` and cleared wrapper outline clipping so `bottom_nav` stays inside `nav_phoenix_rounded_background_container` with a full 360° rounded rim and badge clearance.
- **No more height growth loop**: Fixed padding adjustments on `WDSBottomBar` (`WRAP_CONTENT`) using its initial measured height so `bottom_nav_container` settles cleanly on the first frame.
- **Light theme capsule contrast**: `Theme.backgroundColor` walks ancestors excluding MIUI's dark `DecorView`, and `GlassRim` draws the outer hairline above the specular highlight pass so light mode stays bright and crisp.
- **Floating action buttons clear the capsule**: `fab`, `fabText`, and `extended_mini_fab` (`Ask Meta AI`) lift together by a uniform delta above `capsuleTop`.

### Changed
- **Adaptive per-tab pill width**: `PillGeometry` measures each tab's actual `iconView` + `labelsGroup` bounds instead of fixed slot widths, so compact tabs (`Chats`, `Calls`, `You`) stay snug inside the capsule shoulders while `Updates` and `Communities` expand smoothly without ellipsis truncation.
- **RenderThread springs & live sync**: Capsule motion, touch press/glow, rubber-band tab dragging, and shrink-on-scroll run through `PropertyPlayer` while syncing settings live via `XposedServiceHelper` API 102 remote preferences.
- **Companion app & About**: Dual HyperOS (Miuix) / Material 3 Expressive UI with Material You Monet swatches, realistic 5-tab WhatsApp live preview, and matching `About` page with developer profile card.
