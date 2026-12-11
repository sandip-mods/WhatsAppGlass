<div align="center">

<br/>
<br/>

<img src="docs/media/logo.png" alt="WhatsApp Glass app icon" width="180" />

# WhatsApp Glass

### iOS 26 liquid glass, inside WhatsApp

<br/>

[![Latest release](https://img.shields.io/github/v/release/sandip-mods/WhatsAppGlass?style=for-the-badge&labelColor=0d1117)](https://github.com/sandip-mods/WhatsAppGlass/releases)
[![License](https://img.shields.io/github/license/sandip-mods/WhatsAppGlass?style=for-the-badge&labelColor=0d1117)](LICENSE)
[![Downloads](https://img.shields.io/github/downloads/sandip-mods/WhatsAppGlass/total?style=for-the-badge&labelColor=0d1117&cacheSeconds=3600)](https://github.com/sandip-mods/WhatsAppGlass/releases)

<br/>

[**Download**](#download) · [**Features**](#features) · [**Setup**](#setup) · [**Credits**](#credits) · [**Disclaimer**](#disclaimer)

</div>

> [!IMPORTANT]
> WhatsApp Glass is not affiliated with, endorsed by, or connected to WhatsApp or Meta in any way. It needs Android 13+, root, and LSPosed or Vector (`libxposed` API 102). Use it at your own discretion.

---

<div align="center">

<img src="docs/media/banner.png" alt="WhatsApp Glass" width="100%" />

<h1><a id="features"></a>Features</h1>

<table>
  <tr>
    <td width="50%" valign="top">

#### The glass
- **Floating bar** — your chats, updates, and communities scroll under a capsule of real glass.
- **A lens that bends light** at the edges, just like iOS 26.
- **Light & dark themes** — matches WhatsApp's own theme automatically.
- **Shrinks while you scroll**, comes back when you scroll up.
- **Side rail on tablets**, with its own vertical glass capsule.

#### The pill
- **Slides between tabs** with spring physics (`Chats`, `Updates`, `Communities`, `Calls`, `You`).
- **Adaptive width** — resizes dynamically for every tab label so nothing clips.
- **Drag it** with your finger to switch tabs cleanly.
- **Never freezes**, running smoothly on Android's `RenderThread`.

    </td>
    <td width="50%" valign="top">

#### The app
- **Tune everything live** — blur, tint, lens, size, pill and more, with a live WhatsApp preview.
- **Two styles** — HyperOS (Miuix) or Material 3 Expressive.
- **Make it yours** — light, dark or AMOLED, wallpaper colors or your own key color.
- **One tap to restart WhatsApp** and sync settings via LSPosed remote preferences.

#### Safe by design
- **Only visual** — hooks system Views only; never touches your account, messages or network.
- **If something breaks, it steps aside** — WhatsApp keeps working normally.

    </td>
  </tr>
</table>

<img src="docs/media/pill.gif" alt="The pill sliding between WhatsApp tabs" width="32%" />
<img src="docs/media/scroll.gif" alt="The bar shrinking on scroll inside WhatsApp" width="32%" />
<img src="docs/media/app.gif" alt="The WhatsApp Glass companion app" width="32%" />

</div>

---

<div align="center">

<h1><a id="download"></a>Download</h1>

Grab the latest APK from the [**Releases**](https://github.com/sandip-mods/WhatsAppGlass/releases) page or the [**LSPosed Modules Repo**](https://github.com/Xposed-Modules-Repo/io.github.sandip_mods.whatsappglass/releases).

</div>

---

<div align="center">

<h1><a id="setup"></a>Setup</h1>

</div>

1. Install the APK.
2. In **LSPosed** or **Vector** (API 102), enable **WhatsApp Glass** and tick **WhatsApp** (and/or **WhatsApp Business**).
3. Make sure **WhatsApp Glass** is excluded from root/denylist hiding so settings sync.
4. Open **WhatsApp Glass** and tap **Restart WhatsApp**.

That's it. You'll need **Android 13 or newer**, **root**, and **LSPosed** or **Vector**.

---

<div align="center">

<h1><a id="credits"></a>Credits</h1>

Forked from [**InstaGlass**](https://github.com/maciasdav/InstaGlass) by [**David Macias**](https://github.com/maciasdav).

[Miuix](https://github.com/compose-miuix-ui/miuix) · [KernelSU](https://github.com/tiann/KernelSU) · [LSPosed](https://github.com/JingMatrix/LSPosed) · [Kyant0/backdrop](https://github.com/Kyant0/backdrop)

Adapted for WhatsApp by [**Sandip Mods**](https://github.com/sandip-mods).

</div>

---

<div align="center">

<h1><a id="disclaimer"></a>Disclaimer</h1>

WhatsApp Glass is an independent, personal project. It is **not** associated with WhatsApp, Meta, or any of their parent companies.

</div>

---

<div align="center">

<h1><a id="license"></a>License</h1>

**MIT**. See [LICENSE](LICENSE). The glass shaders come from [Kyant0/backdrop](https://github.com/Kyant0/backdrop) (Apache 2.0) — see [NOTICE](NOTICE).

</div>
