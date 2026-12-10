<div align="center">

<br/>
<br/>

<img src="app/src/main/res/drawable-nodpi/whatsappglass_logo.png" alt="WhatsApp Glass app icon" width="160" />

# WhatsApp Glass

### iOS 26 liquid glass inside WhatsApp

<br/>

[![Latest release](https://img.shields.io/github/v/release/sandip-mods/WhatsAppGlass?style=for-the-badge&labelColor=0d1117)](https://github.com/sandip-mods/WhatsAppGlass/releases)
[![License](https://img.shields.io/github/license/sandip-mods/WhatsAppGlass?style=for-the-badge&labelColor=0d1117)](LICENSE)

</div>

> [!IMPORTANT]
> WhatsApp Glass is not affiliated with, endorsed by, or connected to WhatsApp or Meta in any way. It requires Android 13+ (API 33), root, and LSPosed / Vector (`libxposed` API 102).

---

## Features

- **Floating Liquid Glass Capsule** — Real `RenderNode` backdrop blur, saturation, and Kyant0 AGSL lens refraction over chats, updates, and communities.
- **Adaptive Spring Pill** — Glides across `Chats`, `Updates`, `Communities`, `Calls`, and `You` on Android's `RenderThread`, dynamically sizing to fit tab labels without truncation.
- **Interactive Touch & Drag** — Slide your finger along the capsule to switch tabs with rubber-band physics and under-finger glow.
- **Shrink on Scroll** — Compacts smoothly when scrolling lists down and fades tab labels while keeping icons centered.
- **Automatic Theme Adaptation** — Follows WhatsApp's Light and Dark themes accurately with adaptive rim contrast.
- **Companion Tuning App** — Switch between HyperOS (Miuix) and Material 3 Expressive styles, customize colors/Monet, preview live, and sync via `libxposed` API 102 remote preferences.

## Setup

1. Install **WhatsApp Glass** (`v1.0.1`+).
2. Enable **WhatsApp Glass** in **LSPosed** or **Vector** (API 102) and select **WhatsApp** (`com.whatsapp`) in its scope.
3. Ensure **WhatsApp Glass** is **not** hidden on your root denylist so remote preferences sync properly.
4. Force-stop and reopen WhatsApp.

## Credits

- [InstaGlass](https://github.com/maciasdav/InstaGlass) by David Macias (MIT) — core capsule architecture, spring motion, and UI design.
- [Kyant0/backdrop](https://github.com/Kyant0/backdrop) (Apache 2.0) — AGSL refraction & highlight shaders.
- [Miuix](https://github.com/compose-miuix-ui/miuix) & [KernelSU](https://github.com/tiann/KernelSU) — companion UI components and status card inspiration.
