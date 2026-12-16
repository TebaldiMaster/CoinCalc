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
- **Multi-Platform Ports:** Native **Linux (GTK 4 + Libadwaita)**, **Flutter (`flutter_app/`)** for Windows/iOS/macOS, and **Android Native (`android_kotlin/`)** in Kotlin + Jetpack Compose (unified app icon, Glassmorphism UI, interactive Canvas charts, OWASP security hardening).
- **Diagnostics & Feedback:** Structured error codes (`CC-NET-001`, etc.), optional persistent session logs, and 1-click email error reporting / feedback.

## Tech Stack & Languages

- **Python 3** — Core conversion logic, AST math expression evaluator, HTTPS/JSON providers, settings, offline cache, and private `0600` logging
- **GTK 4 & Libadwaita (PyGObject)** — Native Linux Desktop UI, preferences, animations, and Windows GTK 4 build (`PyInstaller`)
- **Cairo (`pycairo`)** — Hardware-accelerated 2D historical charts and interactive tooltips
- **Dart & Flutter (`flutter_app/`)** — Cross-platform **Material You (Material 3)** builds for **Windows**, **iOS**, and **macOS** (`fl_chart`, `http`, `shared_preferences`, `url_launcher`)
- **Kotlin & Jetpack Compose (`android_kotlin/`)** — Native Android app with **Glassmorphism** & Material 3 UI, `Canvas` charts, `FileProvider` APK self-update flow, and R8/ProGuard hardening (`Gradle`)
- **HTML5, CSS3 & Vanilla JavaScript (`site/`)** — Official multi-language GitHub Pages website and release showcase
- **CSS, SVG / PNG / ICO & Packaging** — Dynamic theming, unified application icon across all platforms, `.deb`, `.flatpak`, **Inno Setup** (`.exe`), `.ipa`, `.dmg`, and **GitHub Actions CI/CD**

## Installation on Linux

### Option 1: Pre-built Packages / Binaries (Recommended)

When available on **GitHub Releases**, **APT**, or **Flathub**:

- **Ubuntu / Zorin OS / Debian (`.deb`):**
  Download the `.deb` package from Releases and install it:
  ```bash
  sudo apt install ./coincalc_0.2.0_all.deb
  ```
- **Flatpak (All Linux distributions):**
  ```bash
  flatpak install flathub com.tebaldi.CoinCalc
  ```

### Option 2: Install & Run from Source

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

2. **Clone the repository and run:**
   ```bash
   git clone https://github.com/YOUR_USER/CoinCalc.git ~/.CoinCalc
   cd ~/.CoinCalc
   python3 main.py
   ```

3. *(Optional)* **Add to your Application Menu:**
   Create `~/.local/share/applications/com.tebaldi.CoinCalc.desktop` pointing `Exec=/usr/bin/python3 /home/YOUR_USER/.CoinCalc/main.py` and `Icon=/home/YOUR_USER/.CoinCalc/assets/coincalc.svg`.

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
- **v0.6:** First expand the simultaneous currency limit up to **10 currencies**, followed by a **top-left 3-mode chart switch** toggling **Multi-source mode** (locked to 2 currencies, auto-closing extra columns, selectable line colors across same/different time windows), **Multi-currency mode** (unlocks 2–10 currencies anchored to the 1st currency with customizable colors defaulting to distinct predominant flag colors), and **Wicks / Candlestick (OHLC) mode** (also locked to 2 currencies); adaptive **50/50 split-screen Charts mode** automatically triggered on **iPad/Tablets** (currencies left / chart right, swappable & toggleable) and **open Foldables (Android Fold & foldable iPhone)** (auto-enabled on unfold across both halves); plus **Windows visual design presets** (**Windows 11**, **Windows 7 / Vista Frutiger Aero**, and classic themes).
- **v0.7:** Centered **Exchange ↔ Ultra Calculator** mode switch below the main header bar (with 3 initial currency+amount operand boxes joined by math operator fields plus an inner **"Free Type"** flip switch supporting currency-function syntax like `BTC(1) + USD(20)` using official currency codes), **and** interactive **in-app tutorials** inside the top-bar **`?` Help** pop-up guiding users through converter workflows, charts, providers, calculator modes, and customization.
