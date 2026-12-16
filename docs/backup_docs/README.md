<div align="center">

🌐 **English** | [Português (Brasil)](docs/README.pt-BR.md) | [Español](docs/README.es.md) | [Deutsch](docs/README.de.md) | [Français](docs/README.fr.md) | [日本語](docs/README.ja.md)

<sub>Changelog: [English](CHANGELOG.md) | [Português (Brasil)](docs/CHANGELOG.pt-BR.md) | [Español](docs/CHANGELOG.es.md) | [Deutsch](docs/CHANGELOG.de.md) | [Français](docs/CHANGELOG.fr.md) | [日本語](docs/CHANGELOG.ja.md)</sub>

# CoinCalc

**A native GTK 4 & Libadwaita currency calculator and exchange rate tracker for Linux.**

[![Version](https://img.shields.io/badge/version-0.5.1-blue.svg)](CHANGELOG.md)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
[![Python](https://img.shields.io/badge/Python-3.10%2B-3776AB.svg)](https://www.python.org/)
[![GTK4](https://img.shields.io/badge/GTK-4-4A86CF.svg)](https://gtk.org/)
[![Libadwaita](https://img.shields.io/badge/Libadwaita-1.5%2B-3584E4.svg)](https://gnome.pages.gitlab.gnome.org/libadwaita/)

</div>

---

## Purpose

**CoinCalc** is designed to feel like a built-in Zorin OS / GNOME application for fast, accurate currency conversions and historical exchange-rate analysis. Whether you are comparing live commercial rates, estimating real-world transfer costs on **Wise** (with fees and taxes), or checking multi-decade currency trends (up to 30 years), CoinCalc keeps everything lightweight, offline-capable, and customizable.

## Features

- **Multi-Currency Converter (2 to 4 Columns):** Compare 2 currencies by default or add up to 4 simultaneous columns (`+`), remove extra columns (`×`), edit bidirectionally in any column, swap adjacent currencies (`⇄`), and automatically remember your last-used currencies.
- **Multiple Live Rate Sources (Dual Fiat + Crypto Engine):**
  - **Fiat:** **Wise** (with **With tax** toggle simulating fees & estimated IOF), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (ECB)**, **Banco Central do Brasil (PTAX)**, **Bank of Canada**, and **Open ExchangeRate-API**.
  - **Crypto & Stablecoins:** **CoinGecko**, **Binance**, **Kraken**, and **Yahoo Finance (Crypto)** supporting 12 established coins/stablecoins (`BTC`, `ETH`, `SOL`, `BNB`, `XRP`, `ADA`, `LTC`, `LINK`, `USDT`, `USDC`, `DAI`, `EURC`) plus **Pearl (`PEARL`)**.
  - **Simultaneous Execution & Auto-Fallback:** Both fiat and crypto sources run together so you can mix any currencies on screen, with automatic source fallback (optional toggle in Settings).
- **Sub-Unit Scale Selector:** Switch units directly below fractional crypto columns (`BTC / mBTC / sat`, `ETH / mETH / Gwei`, `SOL / mSOL / lamport`, `LTC / mLTC / litoshi`).
- **Built-in Math Calculator:** Type arithmetic expressions (`150 + 45`, `200 * 1.15`, `500 / 2`, `%`) directly into any currency field, open via the in-field calculator icon on Desktop (or **Automatic** open-on-focus mode in Settings) with a bottom **Collapse ↑** button, or press `Ctrl+T`.
- **Simple & Charts Modes (`Ctrl+G`):**
  - **Simple Mode:** Clean, compact converter. Automatically restores your original window size when switching back from Charts Mode.
  - **Charts Mode:** Interactive **Cairo** historical chart (default **Year**; dropdown for **1h**, **24h**, **Week**, **15 days**, **Month**, **Quarter**, **Semester**, **Year**, **Decade**, **15y**, **20y**, **30y** [true 1996–2026 on BCB PTAX], and **Custom range** with synced desktop calendar / native mobile pickers & strict `Start < End` validation; unsupported timeframes dimmed/disabled per source) with **Manual/Auto chart source fallback + smart available-source dropdown**, Min, Max, Variation (`%`), and hover tooltips.
- **Retractable Help (`?` / `Ctrl+H`):** Quick header shortcut between Charts and Settings expanding an inline **Shortcuts** drawer.
- **Auto-Refresh & Offline Cache:** Fetches live rates on startup, supports manual refresh (`Ctrl+R`), and saves an offline cache with last-updated timestamp and an offline indicator.
- **Deep Customization, Zoom & Updates (`Ctrl+,` / `Ctrl+S`):**
  - **2 to 10 decimal places**, **Auto-switch source**, and split **Auto-check** / **Auto-update** toggles.
  - **Interface Zoom (`75%–150%`):** `Ctrl + Scroll`, `Ctrl+0` reset, custom percentage in Appearance, and dynamic window-size scaling.
  - **System / Light / Dark** (and **Glassmorphism** default on Android) + accent color presets, custom **font & background colors**, **Keep automatic contrast (`WCAG >= 4.2:1`)**, locale-aware **Date & Time formatting** (`Auto / EU / US`, `Auto / 24h / 12h`), configurable **`Code — Name`** currency labels, mobile **internal calculator vs. numeric symbol keyboard** toggle, and startup/Settings **update notifications & recovery**.
  - **6 languages & Reorganized Settings:** English, Português (Brasil), Español, Deutsch, Français, 日本語 — structured into **General** (*App behavior*, *Sources and Charts*, *Updates and diagnostics*) and **Appearance** (*Display behavior*, *Colors and themes*), plus unified **Help** (**About** with Official Website & dynamic **Other platforms**, **Shortcuts**, **Send feedback**, **Check for updates**, **License**, and Linux-standardized **Changelog**).
- **Diagnostics & Feedback:** Structured error codes (`CC-NET-001`, etc.), optional persistent session logs, and 1-click email error reporting / feedback.

## Tech Stack & Languages

- **Python 3** — Core conversion logic, AST math expression evaluator, HTTPS/JSON providers, settings, offline cache, and private `0600` logging
- **GTK 4 & Libadwaita (PyGObject)** — Native Linux Desktop UI, preferences, animations, and Windows GTK 4 build (`PyInstaller`)
- **Cairo (`pycairo`)** — Hardware-accelerated 2D historical charts and interactive tooltips
- **Dart & Flutter (`flutter_app/`)** — Cross-platform **Material You (Material 3)** builds for **Windows**, **iOS**, and **macOS** (`fl_chart`, `http`, `shared_preferences`, `url_launcher`)
- **Kotlin & Jetpack Compose (`android_kotlin/`)** — Native Android app with **Glassmorphism** & Material 3 UI, `Canvas` charts, `FileProvider` APK self-update flow, and R8/ProGuard hardening (`Gradle`)
- **HTML5, CSS3 & Vanilla JavaScript (`site/`)** — Official multi-language GitHub Pages website and release showcase
- **CSS, SVG / PNG / ICO & Packaging** — Dynamic theming, unified application icon across all platforms, `.deb`, `.flatpak`, **Inno Setup** (`.exe`), `.ipa`, `.dmg`, and **GitHub Actions CI/CD**

## Compatibility & System Requirements

| Platform | Supported OS & Version | Architecture | Package Formats, Source & UI Edition | Runtime Dependencies & Security | Disk Space & Offline Support |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Linux** | Zorin OS 18+, Ubuntu, Debian, Fedora, Arch (X11 / Wayland) | `x86_64` / `arm64` | `.deb`, `.flatpak`, portable `.tar.gz`, source (`coincalc/` — **Native GTK 4 + Libadwaita**, Cairo charts, unified icon) | `.flatpak`: GNOME Platform 47 runtime included; `.deb`/source: Python 3.10+, GTK 4, Libadwaita 1.5+, PyGObject, `pycairo` · OWASP hardening (`0o600` logs, `#RRGGBB` / AST guards) | ~25 MB · Full offline rate cache (`rates_cache.json`) |
| **Windows** | Windows 10 / 11 (64-bit) | `x86_64` | Installer (`-setup.exe`) & Portable (`.zip`) in **Zorin OS Layout (GTK 4)** or **Material You (Flutter `flutter_app/`)**, unified icon | None (GTK 4/Cairo or Flutter engine bundled; per-user install, no admin password; OWASP HTTPS/guards) | ~30 MB (Flutter) to ~65 MB (GTK 4) · Offline cache |
| **Android** | Android 7.0 Nougat – Android 15 (API 24–35) | ARM64 / ARMv7 / x86_64 | Signed `.apk` (`android_kotlin/` — **Kotlin + Jetpack Compose Glassmorphism**, interactive Canvas charts, unified icon) | None (zero telemetry & zero Google Play Services; minimal permissions: Internet + package install on updates; R8, `allowBackup=false`) | ~10 MB · Local offline cache |
| **iOS** | iOS 12+ (iPhone & iPad) | 64-bit (`arm64`) | Unsigned `.ipa` via **Sideload** (`flutter_app/` — **Flutter Material 3**, unified icon) | **AltStore**, **SideStore**, or **Sideloadly** (free Apple ID, 7-day renewal; `ITSAppUsesNonExemptEncryption = false`) | ~20 MB · Local offline cache |
| **macOS** | macOS (Apple Silicon & Intel) | `arm64` (M1–M4) & `x86_64` | Ad-hoc signed `.dmg` (`flutter_app/` — **Flutter Material 3**, unified icon) | None (Flutter engine bundled; bypass Gatekeeper on first launch) | ~45 MB · Local offline cache |

## Installation

> Download pre-built installers and packages from the [**Official Website**](https://tebaldimaster.github.io/CoinCalc/#downloads) or [**GitHub Releases**](https://github.com/TebaldiMaster/CoinCalc/releases).

### 1. Linux (`.deb` / `.flatpak` / Portable `.tar.gz` / Source)

- **Ubuntu / Zorin OS / Debian (`.deb`):**
  Download `CoinCalc-linux-all.deb` from GitHub Releases and install:
  ```bash
  sudo apt install ./CoinCalc-linux-all.deb
  ```
- **Flatpak (Universal Linux bundle):**
  Download `CoinCalc-linux-x86_64.flatpak` from GitHub Releases and install locally *(official **Flathub** listing `com.tebaldi.CoinCalc` is scheduled for `v0.6`)*:
  ```bash
  flatpak install ./CoinCalc-linux-x86_64.flatpak
  ```
- **Portable Archive (`.tar.gz`):**
  Download `CoinCalc-linux-x86_64.tar.gz`, extract, and run:
  ```bash
  tar -xzf CoinCalc-linux-x86_64.tar.gz && python3 CoinCalc-linux/main.py
  ```
- **Run from Source:**
  1. **Install system dependencies:**
     - **Ubuntu / Zorin OS / Debian:**
       ```bash
       sudo apt update
       sudo apt install -y git python3 python3-gi python3-cairo gir1.2-gtk-4.0 gir1.2-adw-1
       ```
     - **Fedora:**
       ```bash
       sudo dnf install -y git python3 python3-gobject python3-cairo gtk4 libadwaita
       ```
     - **Arch Linux:**
       ```bash
       sudo pacman -S --needed git python python-gobject python-cairo gtk4 libadwaita
       ```
  2. **Clone and run:**
     ```bash
     git clone https://github.com/TebaldiMaster/CoinCalc.git ~/.CoinCalc
     cd ~/.CoinCalc
     python3 main.py
     ```
  3. *(Optional)* **Add to your Application Menu** *(the `.deb` installer adds the menu entry automatically; for source installs, run this command once so paths resolve without `$HOME` issues)*:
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

1. Download **`CoinCalc-windows-x86_64-setup.exe`** (Zorin OS GTK 4 look) or **`CoinCalc-flutter-windows-setup.exe`** (Material You Flutter look) — or the matching portable `.zip`.
2. Run the `.exe` installer (no administrator password required). For portable `.zip`, extract and launch `CoinCalc.exe` (`coincalc.exe`).
3. If Windows Defender SmartScreen displays a warning (*"Windows protected your PC"*), click **More info** → **Run anyway**.

### 3. Android (`.apk`)

1. Download **`CoinCalc-android-kotlin.apk`** directly from GitHub Releases or the Official Website on your phone and tap the file to open it.
2. If prompted on first install, tap **Settings** → allow installing apps from unknown sources for your browser/file manager, then confirm **Install**. Future updates inside the app guide you through the installer automatically.

### 4. iOS (`CoinCalc-iOS-unsigned.ipa` Sideload)

1. Download **`CoinCalc-iOS-unsigned.ipa`** and sideload it using **AltStore**, **SideStore**, or **Sideloadly** with your Apple ID.
2. On first launch, go to **Settings → General → VPN & Device Management → Trust** for your developer profile. *(Free Apple IDs require refreshing the signature every 7 days via AltStore/SideStore.)*

### 5. macOS (`CoinCalc-macOS.dmg`)

1. Download **`CoinCalc-macOS.dmg`**, open it, and drag **CoinCalc** into **Applications**.
2. If macOS Gatekeeper blocks the first launch because the build is ad-hoc signed, Right-click → **Open** (or run in Terminal):
   ```bash
   xattr -cr /Applications/coincalc.app
   ```

## Keyboard Shortcuts

| Shortcut | Action |
| :--- | :--- |
| `Ctrl+R` | Refresh exchange rates |
| `Ctrl+G` | Toggle Simple / Charts mode |
| `Ctrl+H` | Toggle Help (?) Shortcuts drawer |
| `Ctrl+T` | Show / hide calculator keypad |
| `Ctrl + Scroll` / `Ctrl+0` | Zoom in / out / reset (100%) |
| `Ctrl+,` or `Ctrl+S` | Open Settings |

## Feedback & Bug Reports

Your feedback helps make **CoinCalc** better!
- **GitHub Issues (Recommended):** [Open an issue on GitHub](https://github.com/TebaldiMaster/CoinCalc/issues/new) with details or steps to reproduce ([view all issues](https://github.com/TebaldiMaster/CoinCalc/issues)).
- **Official Website:** Use the feedback tab on [tebaldimaster.github.io/CoinCalc](https://tebaldimaster.github.io/CoinCalc/) to send a message by email or jump straight to GitHub Issues.
- **Inside the app:** Go to **Settings → Help → Send feedback** or click **Report error** in the status bar to prepare an error report with the session log.

## Privacy

**CoinCalc** does not collect any automatic telemetry, analytics, or personal tracking data.
The **only** data ever gathered is for **error/crash reports and user feedback**, and **even that is completely optional** — nothing is sent in the background. An email draft (`mailto:`) is only opened when you explicitly click **Report error** or **Send feedback**, and providing a reply email address is optional.

## Missing Features (Platform Parity)

> Tracked in [`MISSING_FEATURES.md`](MISSING_FEATURES.md) — non-desktop limitations compared to Desktop Linux (GTK 4):
- **Android Native (`android_kotlin/`):**
  - Silent background auto-update without the OS package-installer confirmation tap is restricted by Android OS outside Google Play (CoinCalc guides unknown-sources permission and launches the `.apk` installer directly).
  - Free-form RGBA color wheel (`Gtk.ColorDialog`): accent, font, and background colors use curated high-contrast preset swatches.
  - Physical keyboard shortcuts (`Ctrl+R`, `Ctrl+G`, `Ctrl+H`, `Ctrl+T`, `Ctrl+0`, `Ctrl+Scroll`): mobile relies on toolbar controls and zoom slider.
- **Flutter (`flutter_app/` — iOS, macOS, Windows):**
  - **iOS:** Apple sandbox restricts in-app `.ipa` installation outside the App Store; CoinCalc shows a guided tutorial (`SideStore`/`AltStore`/`Sideloadly`) pointing to GitHub Releases.
  - **macOS / Portable Windows:** Opens the GitHub Release page for `.dmg` or `.exe`/`.zip` download instead of silent in-place binary replacement (`flatpak update`).
  - Free-form RGBA color wheel: uses curated color presets.
  - Desktop-specific `Ctrl+Scroll` / GTK Revealer zoom gestures (`Ctrl+R`, `Ctrl+G`, `Ctrl+H`, `Ctrl+T`, `Ctrl+0`, `Ctrl+, / Ctrl+S` work on desktop Flutter).
- **Linux Native (`coincalc/` — GTK 4):** No missing features (`flatpak update` runs automatically on Flatpak; `.deb`/tarball open the Release page).

## Planned Features (Roadmap)

> The items below are **planned updates** (not yet implemented):
- **v0.6:** First expand the simultaneous currency limit up to **10 currencies**, followed by a **top-left 3-mode chart switch** toggling **Multi-source mode** (locked to 2 currencies, auto-closing extra columns, selectable line colors across same/different time windows), **Multi-currency mode** (unlocks 2–10 currencies anchored to the 1st currency with customizable colors defaulting to distinct predominant flag colors), and **Wicks / Candlestick (OHLC) mode** (also locked to 2 currencies); adaptive **50/50 split-screen Charts mode** automatically triggered on **iPad/Tablets** (currencies left / chart right, swappable & toggleable) and **open Foldables (Android Fold & foldable iPhone)** (auto-enabled on unfold across both halves); **Windows visual design presets** (**Windows 11**, **Windows 7 / Vista Frutiger Aero**, and classic themes); plus **official Flathub submission** (`com.tebaldi.CoinCalc`).
- **v0.7:** Centered **Exchange ↔ Ultra Calculator** mode switch below the main header bar (with 3 initial currency+amount operand boxes joined by math operator fields plus an inner **"Free Type"** flip switch supporting currency-function syntax like `BTC(1) + USD(20)` using official currency codes), **and** adding interactive **in-app tutorials** inside the existing **`?` Help** area (which currently houses Shortcuts) guiding users through converter workflows, charts, providers, calculator modes, and customization.
