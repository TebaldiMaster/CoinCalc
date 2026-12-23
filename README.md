<div align="center">

🌐 **English** | [Português (Brasil)](docs/README.pt-BR.md) | [Español](docs/README.es.md) | [Deutsch](docs/README.de.md) | [Français](docs/README.fr.md) | [日本語](docs/README.ja.md)

<sub>Changelog: [English](CHANGELOG.md) | [Português (Brasil)](docs/CHANGELOG.pt-BR.md) | [Español](docs/CHANGELOG.es.md) | [Deutsch](docs/CHANGELOG.de.md) | [Français](docs/CHANGELOG.fr.md) | [日本語](docs/CHANGELOG.ja.md)</sub>

# CoinCalc

**Currency calculator and exchange-rate charts for Linux, Android, Windows, macOS and iOS.**

[![Version](https://img.shields.io/badge/version-0.5.3-blue.svg)](CHANGELOG.md)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
[![Python](https://img.shields.io/badge/Python-3.10%2B-3776AB.svg)](https://www.python.org/)
[![GTK4](https://img.shields.io/badge/GTK-4-4A86CF.svg)](https://gtk.org/)
[![Libadwaita](https://img.shields.io/badge/Libadwaita-1.5%2B-3584E4.svg)](https://gnome.pages.gitlab.gnome.org/libadwaita/)

</div>

---

## Purpose

**CoinCalc** is designed to feel like a built-in Zorin OS / GNOME application for fast, accurate currency conversions and historical exchange-rate analysis. Whether you are comparing live commercial rates, estimating real-world transfer costs on **Wise** (with fees and taxes), or checking multi-decade currency trends (up to 30 years), CoinCalc keeps everything lightweight, offline-capable, and customizable.

## Warnings

> Non-implementable operating-system restrictions tracked in [`WARNINGS.md`](WARNINGS.md):
- **Android (`.apk`):** Outside Google Play, Android blocks silent background `.apk` replacement without system package-installer confirmation. CoinCalc guides unknown-sources permission on the first update and launches the `.apk` installer directly.
- **iOS (`.ipa` Sideload):** Apple's sandbox prohibits programmatic `.ipa` installation outside the App Store. CoinCalc opens a step-by-step sideload tutorial (`AltStore` / `SideStore` / `Sideloadly`, with 7-day re-signing for free Apple IDs) pointing to GitHub Releases.
- **macOS (`.dmg`) & Portable Windows (`.zip`):** Opens GitHub Releases for manual download rather than silent background replacement (`flatpak update` on Linux Flatpak). On first macOS launch, allow the app in **System Settings → Privacy & Security → Open Anyway**.

## Release channels

Stable releases are recommended for everyday use. Experimental builds are marked “Pre-release” on GitHub and may contain bugs. Channels are assigned separately for each platform.

| Platform | Stable | Experimental |
| --- | --- | --- |
| Linux | [linux-v0.4.4](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.4.4) | [linux-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.5.2.1-r1) |
| Android | [android-v0.4.4.1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.4.4.1) | [android-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.5.2.1-r1) |
| Windows | [v0.4.3.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.4.3.2) | [windows-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/windows-v0.5.2.1-r1) |
| macOS | [v0.4.3.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.4.3.2) | [macos-v0.5.2.1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/macos-v0.5.2.1) |
| iOS | [ios-v0.4.4](https://github.com/TebaldiMaster/CoinCalc/releases/tag/ios-v0.4.4) | [v0.5.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.5.2) |

The table includes historical packages. macOS and iOS packages are distributed as `.dmg` and `.ipa` without a paid Apple developer signature. Installation instructions and SHA-256 checksums are on the linked release pages.

The shared Rust core exposes versioned C ABI 1.2. Linux uses GTK and Python, Android uses Jetpack Compose and Kotlin, and Windows, macOS and iOS use Flutter and Dart. Version 0.5.3 adds the Exchange and Pay modes with a card tariff catalog. [Privacy policy](docs/privacy.md). [Development branches and repository layout](docs/repository-layout.md).

## Features

- **Multi-Currency Converter (2 to 4 Columns):** Compare 2 currencies by default or add up to 4 simultaneous columns (`+`), remove extra columns (`×`), edit bidirectionally in any column, swap adjacent currencies (`⇄`), and automatically remember your last-used currencies.
- **Multiple Live Rate Sources (Dual Fiat + Crypto Engine):**
  - **Fiat:** **Wise** (with **With tax** toggle displaying currency-pair local acronyms such as `IOF`, `VAT`, `IVA`, `GST`, live dual origin/destination deductions on edit/swap, wrapping text, and a **`?`** tax explainer), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (ECB)**, **Banco Central do Brasil (PTAX)**, **Bank of Canada**, and **Open ExchangeRate-API**.
  - **Crypto & Stablecoins:** **CoinGecko**, **Binance**, **Kraken**, and **Yahoo Finance (Crypto)** supporting 12 established coins/stablecoins (`BTC`, `ETH`, `SOL`, `BNB`, `XRP`, `ADA`, `LTC`, `LINK`, `USDT`, `USDC`, `DAI`, `EURC`) plus **Pearl (`PEARL`)**.
  - **Simultaneous Execution & Auto-Fallback:** Both fiat and crypto sources run together so you can mix any currencies on screen, with automatic source fallback (optional toggle in Settings).
- **Sub-Unit Scale Selector:** Switch units directly below fractional crypto columns (`BTC / mBTC / sat`, `ETH / mETH / Gwei`, `SOL / mSOL / lamport`, `LTC / mLTC / litoshi`).
- **Built-in Math Calculator & 3-Action Copy Bar:** Type arithmetic expressions (`150 + 45`, `200 * 1.15`, `500 / 2`, `%`) directly into any currency field, open via the in-field calculator icon on Desktop (or **Automatic** open-on-focus mode in Settings) with a bottom **Collapse ↑** button, and copy **Result**, **Formula (`𝑓𝑥`)**, or **Summary + Source** per card (with mobile toast confirmation).
- **Simple & Charts Modes (`Ctrl+G`):**
  - **Simple Mode:** Clean, compact converter. Automatically restores your original window size when switching back from Charts Mode.
  - **Charts Mode:** Interactive **Cairo** historical chart (default **Year**; dropdown for **1h**, **24h**, **Week**, **15 days**, **Month**, **Quarter**, **Semester**, **Year**, **Decade**, **15y**, **20y**, **30y** [true 1996–2026 on BCB PTAX], and **Custom range** with synced desktop calendar / native mobile pickers & strict `Start < End` validation; unsupported timeframes dimmed/disabled per source) with **Manual/Auto chart source cascade**, separate **Sync chart source with quotes** setting, **10-color in-card line selector**, Min, Max, Variation (`%`), and hover tooltips.
- **Modal Help (`?` / `Ctrl+H`):** Quick header button opening a modal Help pop-up with an expandable **Shortcuts** drawer and formatted update/Changelog viewers with clickable links.
- **Auto-Refresh & Offline Cache:** Fetches live rates on startup, supports manual refresh (`Ctrl+R`), and saves an offline cache with last-updated timestamp and an offline indicator.
- **Deep Customization, Zoom & Updates (`Ctrl+,` / `Ctrl+S`):**
  - **2 to 10 decimal places**, **Auto-switch source**, and split **Auto-check** / **Auto-update** toggles.
  - **Interface Zoom (`75%–150%`):** `Ctrl + Scroll`, `Ctrl+0` reset, custom percentage in Appearance, and dynamic window-size scaling.
  - **System / Light / Dark** (and **Glassmorphism** default on Android) + accent color presets, custom **font & background colors**, **Keep automatic contrast (`WCAG >= 4.2:1`)**, locale-aware **Date & Time formatting** (`Auto / EU / US`, `Auto / 24h / 12h`), configurable **`Code — Name`** currency labels, mobile **internal calculator vs. numeric symbol keyboard** toggle, and startup/Settings **update notifications & recovery**.
  - **6 languages & Reorganized Settings:** English, Português (Brasil), Español, Deutsch, Français, 日本語 — structured into **General** (*App behavior*, *Sources and Charts*, *Updates and diagnostics*) and **Appearance** (*Display behavior*, *Colors and themes*), plus unified **Help** (**About** with Official Website & dynamic **Other platforms**, **Shortcuts**, **Send feedback**, **Check for updates**, **License**, and Linux-standardized **Changelog**).
- **Diagnostics & Feedback:** Unified alphanumeric error catalog ([`ERRORS_GUIDE.md`](ERRORS_GUIDE.md): `CC-CRASH-001`, `CC-NET-001`, `CC-HIST-002`, etc.), post-crash next-launch prompt, optional persistent logs with **7-day auto-deletion**, sanitized **Formspree** dispatch (`https://formspree.io/f/xbgykaap`), and external **GitHub Issues** fallback.

## Tech Stack & Languages

- **Python 3** — Core conversion logic, AST math expression evaluator, HTTPS/JSON providers, settings, offline cache, desktop shortcut helpers, and private `0600` logging
- **GTK 4 & Libadwaita + Pango (`PyGObject`)** — Native Linux Desktop UI, formatted Markdown/link rendering, preferences, animations, and Windows GTK 4 build (`PyInstaller`)
- **Cairo (`pycairo`)** — Hardware-accelerated 2D historical charts and interactive tooltips
- **Dart & Flutter (`flutter/`)** — Cross-platform **Material You (Material 3)** builds for **Windows**, **iOS**, and **macOS** (`fl_chart`, `http`, `shared_preferences`, `url_launcher`)
- **Kotlin & Jetpack Compose (`platforms/android/`)** — Native Android app with **Glassmorphism** & Material 3 UI, `Canvas` charts, physical keyboard shortcuts, `FileProvider` APK self-update flow, and R8/ProGuard hardening (`Gradle`)
- **HTML5, CSS3 & Vanilla JavaScript (`site/`)** — Official multi-language GitHub Pages website, release showcase, and **Formspree REST API** support workflow
- **CSS, SVG / PNG / ICO & Packaging** — Dynamic theming, unified application icon across all platforms, `.deb`, `.flatpak`, **Inno Setup** (`.exe`), `.ipa`, `.dmg` (`/Applications` symlink), and **GitHub Actions CI/CD**

## Compatibility & System Requirements

| Platform | Supported OS & Version | Architecture | Package Formats, Source & UI Edition | Runtime Dependencies & Security | Disk Space & Offline Support |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Linux** | Zorin OS 18+, Ubuntu, Debian, Fedora, Arch (X11 / Wayland) | `x86_64` | `.deb`, `.flatpak`, portable `.tar.gz`, source (`platforms/linux/coincalc/` — **Native GTK 4 + Libadwaita**, Cairo charts, unified icon) | `.flatpak`: GNOME Platform 50 runtime included; `.deb`/source: Python 3.10+, GTK 4, Libadwaita 1.5+, PyGObject, `pycairo` · OWASP hardening (`0o600` logs, `#RRGGBB` / AST guards) | ~25 MB · Full offline rate cache (`rates_cache.json`) |
| **Windows** | Windows 10 / 11 (64-bit) | `x86_64` | Installer (`-setup.exe`) & Portable (`.zip`) (`flutter/`), unified icon | None (Flutter engine bundled; per-user install, no admin password; OWASP HTTPS/guards) | ~30 MB · Offline cache |
| **Android** | Android 7.0 Nougat – Android 15 (API 24–35) | ARM64 / ARMv7 / x86_64 | Signed `.apk` (`platforms/android/` — **Kotlin + Jetpack Compose Glassmorphism**, interactive Canvas charts, unified icon) | None (zero telemetry & zero Google Play Services; minimal permissions: Internet + package install on updates; R8, `allowBackup=false`) | ~10 MB · Local offline cache |
| **iOS** | iOS 15+ (iPhone & iPad) | 64-bit (`arm64`) | Unsigned `.ipa` via **Sideload** (`flutter/` — **Flutter Material 3**, unified icon) | **AltStore**, **SideStore**, or **Sideloadly** (free Apple ID, 7-day renewal; `ITSAppUsesNonExemptEncryption = false`) | ~20 MB · Local offline cache |
| **macOS** | macOS 12+ (Apple Silicon & Intel) | `arm64` (M1–M4) & `x86_64` | Ad-hoc signed `.dmg` (`flutter/` — **Flutter Material 3**, unified icon) | None (Flutter engine bundled; allow in Privacy & Security on first launch) | ~45 MB · Local offline cache |

## Installation

> Download pre-built installers and packages from the [**Official Website**](https://tebaldimaster.github.io/CoinCalc/#downloads) or [**GitHub Releases**](https://github.com/TebaldiMaster/CoinCalc/releases).

### 1. Linux (`.deb` / `.flatpak` / Portable `.tar.gz` / Source)

- **Ubuntu / Zorin OS / Debian (`.deb`):**
  Download `CoinCalc-linux-0.5.3-amd64.deb` from GitHub Releases and install:
  ```bash
  sudo apt install ./CoinCalc-linux-0.5.3-amd64.deb
  ```
- **Flatpak (Universal Linux bundle):**
  Download `CoinCalc-linux-0.5.3-x86_64.flatpak` from GitHub Releases and install locally *(official **Flathub** listing `com.tebaldi.CoinCalc` is scheduled for `v0.6`)*:
  ```bash
  flatpak install ./CoinCalc-linux-0.5.3-x86_64.flatpak
  ```
- **Portable Archive (`.tar.gz`):**
  Download `CoinCalc-linux-0.5.3-x86_64.tar.gz`, extract, and run:
  ```bash
  tar -xzf CoinCalc-linux-0.5.3-x86_64.tar.gz && python3 CoinCalc-linux/main.py
  ```
- **Run from Source:**
  1. **Install system dependencies:**
     - **Ubuntu / Zorin OS / Debian:**
       ```bash
       sudo apt update
       sudo apt install -y git python3 python3-gi python3-gi-cairo gir1.2-gtk-4.0 gir1.2-adw-1
       ```
     - **Fedora:**
       ```bash
       sudo dnf install -y git python3 python3-gobject python3-cairo gtk4 libadwaita
       ```
     - **Arch Linux:**
       ```bash
       sudo pacman -S --needed git python python-gobject python-cairo gtk4 libadwaita
       ```
  2. **Install Rust** from [rustup.rs](https://rustup.rs) and a C compiler (`gcc`). They build the shared core.
  3. **Clone, build the core and run:**
     ```bash
     git clone https://github.com/TebaldiMaster/CoinCalc.git ~/.CoinCalc
     cd ~/.CoinCalc
     cargo build --release --locked --manifest-path core/Cargo.toml
     python3 main.py
     ```
  4. *(Optional)* **Add to your Application Menu** *(the `.deb` installer adds the menu entry automatically; for source installs, run this command once so paths resolve without `$HOME` issues)*:
     ```bash
     cat << EOF > ~/.local/share/applications/com.tebaldi.CoinCalc.desktop
     [Desktop Entry]
     Type=Application
     Name=CoinCalc
     Exec=/usr/bin/python3 $HOME/.CoinCalc/main.py
     Icon=$HOME/.CoinCalc/assets/coincalc.svg
     Terminal=false
     Categories=Utility;Finance;Calculator;
     EOF
     ```

### 2. Windows (`-setup.exe` / Portable `.zip`)

1. Download **`CoinCalc-Windows-0.5.3-x64-setup.exe`** or the portable **`CoinCalc-Windows-0.5.3-x64.zip`**.
2. Run the `.exe` installer (no administrator password required). For portable `.zip`, extract and launch `CoinCalc.exe` (`coincalc.exe`).
3. If Windows Defender SmartScreen displays a warning (*"Windows protected your PC"*), click **More info** → **Run anyway**.

### 3. Android (`.apk`)

1. Download **`CoinCalc-android-0.5.3.apk`** directly from GitHub Releases or the Official Website on your phone and tap the file to open it.
2. If prompted on first install, tap **Settings** → allow installing apps from unknown sources for your browser/file manager, then confirm **Install**. Future updates inside the app guide you through the installer automatically.

### 4. iOS (`CoinCalc-iOS-0.5.3.ipa` Sideload)

1. You need a computer, a cable, an Apple Account (a free one works), and iOS 15 or later. Download **`CoinCalc-iOS-0.5.3.ipa`** on the computer.
2. Install Sideloadly on Windows or Mac. On Windows, also install iTunes and iCloud from Apple’s website, not from the Microsoft Store. Connect the iPhone or iPad, drag **`CoinCalc-iOS-0.5.3.ipa`** into Sideloadly, enter your Apple Account, and start.
3. On iOS 16 or later, go to Settings → Privacy & Security → Developer Mode, at the bottom of the list, turn it on, and restart the device.
4. Go to Settings → General → VPN & Device Management, tap your Apple Account, then Trust. Now open CoinCalc.
5. With a free account, the app stops opening after 7 days, and you can have up to 3 apps installed this way. To renew, repeat step 2 with the same account, without deleting the app. AltStore Classic and SideStore are alternatives that renew apps in the background.

Official help: [Sideloadly](https://sideloadly.io/) · [AltStore Classic](https://faq.altstore.io/) · [SideStore](https://docs.sidestore.io/)

### 5. macOS (`CoinCalc-macOS-0.5.3.dmg`)

1. Requires macOS 12 or later. Download and open **`CoinCalc-macOS-0.5.3.dmg`**, then drag CoinCalc into Applications.
2. Open CoinCalc. macOS shows a warning because the app does not have the paid Apple certificate. Close the warning without moving the app to the Trash.
3. Go to System Settings → Privacy & Security, scroll to Security, and click Open Anyway. The button is available for about an hour. Confirm with your password. This is only needed the first time you open each version.
4. If macOS says the app is damaged or the button does not appear, download the file again from the release page. If it still happens, run in Terminal:
   ```bash
   xattr -dr com.apple.quarantine /Applications/coincalc.app
   ```

Official help: [Apple](https://support.apple.com/102445)

## Keyboard Shortcuts

| Shortcut | Action |
| :--- | :--- |
| `Ctrl+R` | Refresh exchange rates |
| `Ctrl+G` | Toggle Simple / Charts mode |
| `Ctrl+H` | Toggle Help (?) Shortcuts modal |
| `Ctrl + Scroll` / `Ctrl+0` | Zoom in / out / reset (100%) |
| `Ctrl+,` or `Ctrl+S` | Open Settings |

## Feedback & Bug Reports

Your feedback helps make **CoinCalc** better!
- **GitHub Issues (Recommended):** [Open an issue on GitHub](https://github.com/TebaldiMaster/CoinCalc/issues/new) with details or steps to reproduce ([view all issues](https://github.com/TebaldiMaster/CoinCalc/issues)).
- **Official Website:** Use the feedback form on [tebaldimaster.github.io/CoinCalc](https://tebaldimaster.github.io/CoinCalc/) to submit directly via **Formspree** (with automatic bug error-code detection and GitHub Issue fallback).
- **Inside the app:** Go to **Settings → Help → Send feedback** or click **Send report** in any error/crash dialog to submit sanitized diagnostics with recent logs via Formspree or open an external GitHub Issue (see [`ERRORS_GUIDE.md`](ERRORS_GUIDE.md)).

## Privacy

**CoinCalc** does not collect any automatic telemetry, analytics, or personal tracking data.
The **only** data ever sent is for explicit **user feedback or error/crash reports** (`Formspree` POST or optional **GitHub Issue**), and **nothing is ever sent automatically**. Reply email addresses and user-context notes are completely optional, emails/tokens are scrubbed from logs before leaving your device, and local session logs default to automatic deletion after **7 days**.

## Missing Features (Platform Parity)

> Tracked in [`MISSING_FEATURES.md`](MISSING_FEATURES.md) (OS-impossible update restrictions are tracked separately in [`WARNINGS.md`](WARNINGS.md)):

No missing features.

## Planned Features (Roadmap)

> The items below are **planned updates** (not yet implemented):
- **v0.6:** First expand the simultaneous currency limit up to **10 currencies**, followed by a **top-left 3-mode chart switch** toggling **Multi-source mode** (locked to 2 currencies, auto-closing extra columns, selectable line colors across same/different time windows), **Multi-currency mode** (unlocks 2–10 currencies anchored to the 1st currency with customizable colors defaulting to distinct predominant flag colors), and **Wicks / Candlestick (OHLC) mode** (also locked to 2 currencies); adaptive **50/50 split-screen Charts mode** automatically triggered on **iPad/Tablets** (currencies left / chart right, swappable & toggleable) and **open Foldables (Android Fold & foldable iPhone)** (auto-enabled on unfold across both halves); **Windows visual design presets** (**Windows 11**, **Windows 7 / Vista Frutiger Aero**, and classic themes); plus **official Flathub submission** (`com.tebaldi.CoinCalc`).
- **v0.7:** Centered **Exchange ↔ Ultra Calculator** mode switch below the main header bar (with 3 initial currency+amount operand boxes joined by math operator fields plus an inner **"Free Type"** flip switch supporting currency-function syntax like `BTC(1) + USD(20)` using official currency codes), **and** adding interactive **in-app tutorials** inside the existing **`?` Help** area (which currently houses Shortcuts) guiding users through converter workflows, charts, providers, calculator modes, and customization.
