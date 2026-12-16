# Changelog

All notable changes to **CoinCalc** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.5.1] - 2026-12-16

### Fixed & Added (All Platforms: Linux GTK 4, Flutter & Android Kotlin)
- **Genuine 30-Year History Fix (`30y`):** Sliced **BCB PTAX** historical requests into `<= 10`-year windows using `$select=cotacaoVenda,dataHoraCotacao` so every response stays under `2 MB` and renders a true **30-year span (1996–2026)**; removed unsupported `30y` from **Yahoo Finance** and **Yahoo Crypto** (whose `=X` series only starts in Nov/2003), cleanly dimming and disabling `30y` on Yahoo/Wise under Option B.
- **New Chart Periods (`15d`, `3m`, `6m`) & `Year` Default:** Added **15 days**, **Quarter (`3m`)**, and **Semester (`6m`)** across all compatible providers and languages (`1h → 24h → Week → 15 days → Month → Quarter → Semester → Year → Decade → 15y → 20y → 30y → Custom`), and changed the first-run default timeframe from `Week` to **`Year` (`year`)**.
- **Unified Charts Icon (`Ctrl+G`) & Retractable Help (`?` / `Ctrl+H`):** Replaced the top-bar *"Simple / Advanced"* text button with Android's **chart icon** and *"Show charts"* hover tooltip (`Ctrl+G` on Desktop; *"Advanced"* mode renamed to **Charts** across all 6 languages); added a **`?` Help** toggle button between Charts and Settings (`"Help"` tooltip, `Ctrl+H` on Desktop) expanding a retractable **Shortcuts** panel directly below. *(Interactive Help tutorials scheduled for `v0.8.0`.)*
- **Unified Calculator Behavior & Desktop In-Field Trigger:** Unified *"Calculator behavior"* under **Settings → General → App behavior** across Desktop and Mobile; on Desktop (GTK 4 & Flutter Desktop), removed the top-bar calculator button, shows the calculator icon **inside** the focused currency input (`Manual` default opens on icon click or `Ctrl+T`; `Automatic` opens on field focus and collapses when clicking outside), and added a bottom **`Collapse ↑`** button below the keypad.
- **Reorganized Settings Tabs & Clear Labels:** Split **General** into **App behavior**, **Sources and Charts** (*Fontes de cotação e gráficos* / *Fuentes de cotización y gráficos*), and **Updates and diagnostics**, and split **Appearance** into **Display behavior** (*Language → Date format → Time format → Default display mode → Currency display → Decimal places → Interface zoom %*) and **Colors and themes** (fixing duplicate *"Custom color"* labels into **Custom accent color** and **Custom font color**).
- **Linux Changelog Display Standard Across All 6 Languages:** Established English `CHANGELOG.md` as the 1:1 structural reference (`coincalc-linux-changelog-standard` skill), stripped the web navigation bar (`🌐 [...]`) and raw relative Markdown links in the Linux GTK 4 viewer (and Flutter), aligned all 5 translated Changelogs to match English 1:1, and localized Android Kotlin's in-app Changelog viewer across all 6 languages.

## [0.5.0] - 2026-12-16

### Added & Improved (All Platforms: Linux GTK 4, Flutter & Android Kotlin)
- **Long-Term Chart Periods (`15y`, `20y`, `30y`) & Custom Date Range:** Added **15 years**, **20 years**, **30 years**, and **Custom range** across Yahoo Finance, Yahoo Crypto, Frankfurter (since 1999), BCB PTAX (`$top=15000`), Bank of Canada, and Binance while preserving Wise bridge charts and keeping unsupported periods dimmed & disabled in the menu (Option B).
- **Platform-Native Custom Date Pickers & Strict Validation:** Desktop builds (Linux, Windows, macOS) provide masked text boxes with drawn `/` slashes (`DD/MM/YYYY` / `MM/DD/YYYY`) synchronized with a built-in calendar popover, whereas mobile apps (Android, iOS) open native system date-picker dialogs. Inverting `Start Date < End Date` displays a theme-aware red inline notice with a thin border.
- **Manual/Auto Chart Source Fallback & Smart Dropdown:** Added **Chart auto-fallback source** in **Settings → General** (defaulting to **Manual**), restricting `auto_fallback_source` to quote conversion only. When a chart lacks data in Manual mode, CoinCalc probes free compatible providers and shows an opaque dropdown listing only sources with available history (keeping Wise quote/fee settings intact).
- **Global Locale-Aware Date & Time Formatting:** Status timestamps, chart X-axis/tooltips, date pickers, and session logs adapt dynamically to the selected language and new **Appearance** selectors (**Date format**: `Auto`, `European DD/MM/YYYY`, `American MM/DD/YYYY`; **Time format**: `Auto`, `24-hour`, `12-hour AM/PM`).
- **Appearance Order:** Moved **Currency display** to the **1st option** in **Settings → Appearance** across GTK 4, Flutter, and Android Kotlin.

## [0.4.4.1] - 2026-12-15 (Android)

### Fixed & Improved (Android Kotlin Only)
- **100% Opaque Dropdown Menus Everywhere:** Set `opaqueSurface` for `surfaceContainer*` in the Glass theme `colorScheme` and explicit opaque `containerColor` (`tonalElevation = 0.dp`) on all 9 Android `DropdownMenu` popups (Advanced Mode chart period selector, header currency-source selector, and all Settings dropdowns), eliminating translucent dropdowns while keeping Glass cards frosted.
- **Zorin / Libadwaita-Style Rounded About Buttons:** Redesigned the Android **About** pop-up links (`Official Website`, `GitHub`, `Flathub`, and expandable `Other platforms`) as tightly grouped, lightweight rounded boxes (`16.dp` outer / `6.dp` inner corners, `3.dp` spacing) with a cleanly contrasted surface tint (`#242A38` on dark / `#E7ECF5` on light). *(Linux and iOS stay on `0.4.4`; Windows and macOS stay on `0.4.3.2`.)*

## [0.4.4] - 2026-12-15

### Added & Fixed (Linux GTK 4, Android Kotlin & iOS)
- **Adaptive Auto-Contrast Mode (Linux GTK 4 & Android):** Added the **Keep automatic contrast** toggle in **Appearance** (enabled by default). Custom light/dark background colors automatically adapt card surfaces, entry/button borders, muted text, and foreground contrast (`WCAG >= 4.2:1`) so text and borders always remain readable.
- **Linux GTK 4 Markdown Changelog, Non-Selected License & Neutral About Menu:** Rendered Changelog Markdown headings, bold/italic, inline code, bullet lists, and links cleanly with Pango markup, replaced the auto-highlighting License view with a non-preselected scrollable `Gtk.TextView`, and disabled selection-accent blue tinting on the collapsible **Other platforms** row in About so it matches the neutral list palette.
- **Android About Pop-up Crash Fix & Upward Collapse Arrow (Android & iOS):** Restored Android's **About** modal `AlertDialog` (matching License & Changelog) using raster PNG `R.drawable.ic_launcher_fg` (preventing Compose adaptive-icon XML crash); changed the mobile keypad **Collapse** button icon to point upward (`↑`) on Android and iOS (`v0.4.4` isolated releases for Linux, Android, and iOS; Windows and macOS remain unchanged on `v0.4.3.2`).

## [0.4.3.2] - 2026-12-15

### Fixed & Improved (All Platforms)
- **Clearer Auto-Switch Source Labels (PT-BR & ES across GTK 4, Flutter & Android):** Updated `auto_fallback` in Portuguese to **"Trocar fonte de cotação automaticamente"** and Spanish to **"Cambiar fuente de cotización automáticamente"** so quote source switching is never confused with font color settings (French unchanged).
- **Dynamic Theme Text/Icon Colors & Opaque Android Settings:** Provided `LocalContentColor` across Android's root `Scaffold` and translucent surfaces so the swap arrow (`⇄`), *"With tax (Wise)"*, and top-bar icons always honor the theme/custom font color; updated Flutter `buildTheme` so custom font colors tint icons and secondary labels too; enforced **100% opaque** Settings panels on Android.
- **Swap (`⇄`) Recalculation & Chart Sync:** Fixed `getPairRate()` and swap handlers on Android and Flutter so swapping adjacent currencies keeps the top amount fixed, swaps scale selectors, immediately recalculates lower fields, and refreshes Wise fees; GTK 4 desktop swap now also refreshes the chart in Advanced Mode.
- **Collapsible Mobile Keypad & Tap-Outside Dismiss (Android & Flutter):** Added a bottom **Collapse** button inside the calculator keypad and background tap dismissal outside input fields.
- **In-App About Screen with Back Navigation (Android & Flutter):** Replaced the cramped About modal dialog with a dedicated in-app page featuring a top bar back arrow (`←`) alongside Website, GitHub, Flathub, and collapsible Other Platforms links.
- **Update Checker Resilience & Up-to-Date Notice (All Platforms):** Added direct GitHub Releases web-redirect fallback (avoiding API rate-limit false errors) plus explicit notification showing the current version number when already up to date.

## [0.4.3.1] - 2026-12-15

### Added & Improved
- **About Dialog Website & Dynamic Other Platforms Menu (GTK 4, Flutter & Android Kotlin):**
  - Added clickable **Official Website** link (`https://tebaldimaster.github.io/CoinCalc/`) directly above the GitHub link.
  - Replaced the previous generic `Mobile` item with a collapsible **Other platforms** menu displaying only the other builds (e.g., Linux hides `Linux` and lists `Android`, `iOS`, `macOS`, `Windows`; Android hides `Android` and lists `Linux`, `iOS`, `macOS`, `Windows`), each linking directly to the official downloads page.
- **Desktop GTK 4 About Window Spacing & Dynamic Resizing:** Added extra bottom padding and automatic height expand/retract when opening or closing the **Other platforms** menu.

## [0.4.3] - 2026-12-15

### Added
- **Unified Desktop App Icon Across All Platforms:** Rendered desktop [`assets/coincalc.svg`](assets/coincalc.svg) into `.png`, `.ico`, and Android adaptive `mipmap-*` assets for **Android Kotlin**, **Flutter** (iOS, macOS, Windows), and **Windows GTK 4** (`.exe` / Inno Setup).
- **Android Kotlin Feature Parity & Glassmorphism UI:**
  - New **Glass** default dark theme inspired by Semifusa Android Player with ambient glow orbs, frosted translucent cards, and tabbed Settings (**General**, **Appearance**, **Help**).
  - Implemented **Advanced Mode + interactive Canvas historical charts** (touch/drag tooltip, `Min`/`Max`/`Var %`, disabled unsupported timeframes), full 28 fiat + 13 crypto list with search, swap buttons, copy value & summary actions, unit rates, offline cache, session logs, and all fiat/crypto providers (`Yahoo`, `AwesomeAPI`, `BCB`, `BoC`, `Kraken`).
- **Mobile Input UX & Visible Currency Button Borders (Android & Flutter Mobile):**
  - Added mobile-only option in **Settings → Appearance** to choose between **Internal calculator (default)** and **Numeric keyboard with symbols**.
  - In **Internal calculator** mode, the OS keyboard is suppressed and the calculator dynamically retracts and expands directly below the focused currency field.
  - Added crisp visible borders to currency selector buttons on Android Kotlin and Flutter for clear Dark/Glass affordability.
- **Currency Label Format & Custom Background Color (All Platforms):**
  - Changed default currency display format to **Code — Name** (e.g., `USD — US Dollar`), configurable in **Appearance** (*Code only*, *Code & name*, *Name only*), alongside customizable **Background color** (`Auto / Custom`).
- **Startup Update Popup, Auto-Update Recovery & Guided Mobile Flow:**
  - Added startup update alert (**Update now**, **Remind me later**, **Cancel**), Settings update invite (`current → latest`, one-sentence summary, **View changes**), auto-update failure dialog (**Report error**, **Try again**), guided Android unknown-sources permission flow + `.apk` installer, and iOS sideload tutorial dialog.

### Changed & Security
- **Fiat-Only `+` Addition:** Pressing `+` never automatically adds crypto; uncalculable auto-added fiat currencies swap cleanly to a calculable fiat currency.
- **OWASP Security Hardening:** Enforced private `0o600` user session logs (removed `/tmp` logging), strict `#RRGGBB` CSS hex validation, AST/recursion depth and exponent caps, HTTPS-only + redirect/2 MB payload guards, CRLF sanitization in `reply_email`, and Android R8 minification, `allowBackup="false"`, `usesCleartextTraffic="false"`, and `network_security_config.xml`.
- **Flutter Chart Parity & CI Reliability:** Added `bcb`/`boc`/`kraken`/`yahoo_crypto` history + interactive tooltips in Flutter, added missing `MISSING_FEATURES.md` tracker, and hardened GitHub Release asset uploads with retry loops.

## [0.4.2] - 2026-12-14

### Fixed
- **Crypto Historical Charts (All 4 Crypto Providers):**
  - Fixed **CoinGecko** & **Binance** history for **Fiat → Crypto** pairs (`USD -> BTC`, `BRL -> PEARL`, etc.) via automatic inversion.
  - Implemented **Kraken** historical OHLC chart fetching (`day`, `week`, `month`, `year`).
  - Fixed **Yahoo Finance (Crypto)** for non-USD fiat pairs (`BTC -> BRL`, `USD -> BTC`) by bridging `{CRYPTO}-USD` with `USD{FIAT}=X`.
  - Enabled automatic chart-source fallback when `auto_fallback_source` is active (e.g., `PEARL -> BRL` falls back to CoinGecko).
- **Distinct Chart vs. Rate Error Dialogs (`CC-HIST-002`):**
  - Chart history failures now open a dedicated `CC-HIST-002` error dialog clarifying that only the **chart history** failed while live currency conversion values remain active.
- **Window Resize & Memory Freeze Fix (`window.py`, `chart.py`, `currency_column.py`):**
  - Eliminated the GTK 4 `ScrolledWindow`/`Revealer`/`DrawingArea` layout-oscillation loop when collapsing from Advanced Mode to Simple Mode with crypto columns (`NEVER` horizontal scroll policy, ellipsized rate label, immediate collapse, and scale-aware base height).
  - Window now cleanly expands and retracts for **both** the **Calculator Keypad** (`Ctrl+T`) and **Advanced Mode** (`Ctrl+M`).
- **Consistent Chart Period Availability & Auto-Collapse on Duplicate Pair (`chart.py`, `window.py`, Flutter `home_screen.dart`):**
  - Period dropdown sensitivity and dimmed state now consistently match the active chart source (synced immediately on source/currency changes and on popover open, no longer oscillating when a fallback provider fetches data).
  - Switching a column from Crypto to Fiat while in Advanced Mode when the other column is already `USD` (creating `USD → USD`) now automatically collapses Advanced Mode back to Simple Mode cleanly without triggering `CC-HIST-002`.
- **Wise Small-Amount & Tax Deduction Display Fix (`providers.py`, `currency_column.py`, `window.py`, Flutter, Android Kotlin):**
  - Fixed Wise unexpectedly falling back to another provider when the entered amount is below Wise's minimum transfer threshold (e.g., `1.0` or `sat` fractions): `fetch_wise_rates` now retries per-target with `1000.0` instead of failing and triggering `auto_fallback_source`.
  - Restored and enhanced the Wise **"With Tax"** (`Com imposto`) deduction description on a dedicated line below converted values showing both **deducted fee amount and percentage** (`-symbol value (-pct%)`).
  - Fixed operator precedence in `fetch_combined_rates` when validating mixed Fiat + Crypto rates.
- **Core Features Spec & Visual Verification Skill:**
  - Added internal Core Features regression checklist, headless Xvfb screenshot capture ([`tests/capture_screenshots.py`](tests/capture_screenshots.py)), and the `coincalc-verify` skill to validate functional and visual integrity across updates.
- **True 24h Day & 1h Chart Periods + Crypto Day Stability:**
  - Added **`Hour (1h)`** (`hour`) chart period across providers and updated **`Day (24h)`** (`day`) to always display the **last 24 hours** (using `range=2d` and anchoring `1h`/`24h` cutoffs to the latest available market timestamp so forex rollover pauses do not trigger `CC-HIST-002`).
  - Added timestamp alignment for crypto-to-crypto pairs, finite-value sanitization in Cairo, and response-type guards in Binance/Kraken/CoinGecko.

## [0.4.1] - 2026-12-14

### Added
- **Android Native Port (Kotlin + Jetpack Compose / Material You) (`android_kotlin/`):**
  - Complete Material 3 / Material You Android app with dynamic system colors, grouped `[Fiat | Crypto] + Source` pill, 2–4 currency cards, sub-unit scale selectors, math expression evaluator, and `mailto:` error reporting.
  - Added `.github/workflows/build-android-kotlin.yml` for automated APK builds.
- **In-App Changelog Viewer & Unified Help Menu (`Settings → Help`):**
  - Added a **Changelog** option inside **Settings → Help** across all versions and all 6 languages (`pt_BR`, `en`, `es`, `de`, `fr`, `ja`).
  - Made **About** a clickable item opening a dedicated dialog and grouped all Help options (**About**, **Shortcuts**, **Send feedback**, **Check for updates**, **License**, **Changelog**) together without separate section headers across Linux GTK 4, Flutter, and Android Kotlin.
- **Split Update Preferences (`Settings → General`):**
  - Separated **Check for updates automatically** (`auto_check_updates`) from **Update automatically** (`auto_update`); **Update automatically** is visually disabled until automatic checking is enabled.
- **Automatic Source Fallback (`Settings → General`):**
  - Enabled by default (`auto_fallback_source`): automatically switches to a compatible fiat or crypto source when the selected one does not support a currency on screen (e.g., switching to CoinGecko for `PEARL`), with a toggle in **Settings → General** to disable it and keep manual selection.
- **Intuitive Source Switch Pill (`window.py` & `home_screen.dart`):**
  - Grouped the `[Fiat | Crypto]` switch together with its active source dropdown inside a single rounded pill container.

### Fixed
- **Currency Switching & Missing Rate Error Window:**
  - Automatically syncs the source view (`Fiat` / `Crypto`), clears stale sub-unit scales, recalculates immediately when switching currencies, and opens an error dialog (`CC-SRC-003` / `CC-NET-001`) whenever a rate cannot be computed.

## [0.4.0] - 2026-12-14

### Added
- **Cryptocurrencies & Stablecoins (Both Linux GTK 4 & Flutter):**
  - Added 12 established cryptocurrencies & stablecoins (`BTC`, `ETH`, `SOL`, `BNB`, `XRP`, `ADA`, `LTC`, `LINK`, `USDT`, `USDC`, `DAI`, `EURC`) plus **Pearl (`PEARL`)**.
  - Added a **Fiat | Crypto** switch per column (filtering currency search by category) and a compact **Fiat | Crypto** source view switch in the headerbar while **both** fiat and crypto sources run simultaneously to allow mixing fiat and crypto in the same conversion.
  - Added crypto providers: **CoinGecko**, **Binance**, **Kraken**, and **Yahoo Finance (Crypto)** with historical chart support.
- **Sub-Unit Scale Switch:**
  - Added a segmented scale selector below fractional crypto columns (e.g. `BTC / mBTC / sat`, `ETH / mETH / Gwei`, `SOL / mSOL / lamport`, `LTC / mLTC / litoshi`).
- **Zoom, Responsive Scaling & Calculator Visibility:**
  - Added interface zoom via `Ctrl + Scroll` (fixed steps: `75%`, `90%`, `100%`, `115%`, `130%`, `150%`), `Ctrl+0` reset, and custom percentage control in **Settings → Appearance** (plus entry in **Settings → Help → Shortcuts**).
  - Added dynamic window-size scaling when resizing or maximizing, and increased the live math expression preview font size by ~4–5 pt.

## [0.3.1] - 2026-12-14

### Added
- **Central Bank Providers (Both Linux GTK 4 & Flutter):**
  - Renamed `Banco Central (PTAX)` to **Banco Central do Brasil (PTAX)** for clarity.
  - Added **Bank of Canada** (`boc`) using the public Valet API for daily rates and historical charts (`week`, `month`, `year`, `decade`).
- **About & Links Section (`Settings → Help` in Both Versions):**
  - Turned **Tebaldi** into a subtle clickable hyperlink to `https://github.com/TebaldiMaster`.
  - Added visible **GitHub**, **Flathub**, and **Mobile (APK / iOS)** link slots (currently displaying *coming soon* / *em breve*).

### Fixed
- **Wise "With tax" Toggle (`window.py` & `home_screen.dart`):**
  - Toggling **With tax** off/on now keeps the 1st currency block as the fixed reference and only recalculates blocks 2 through N.

## [0.3.0] - 2026-12-14

### Added
- **Flutter Multi-Platform App (`flutter_app/`):**
  - Material 3 implementation targeting **Android**, **iOS**, and **Windows** with responsive layouts (side-by-side columns on desktop/tablet, stacked cards on mobile).
  - Full feature parity: 2–4 currencies, bidirectional editing, 6 rate providers (including Wise with tax option), math expression evaluator, keypad, `fl_chart` historical charts, 6 languages, offline cache, error reporting (`mailto:`), and session/persistent logging.
- **License & Privacy Documentation:**
  - Added MIT [LICENSE](LICENSE) and linked **License** viewer directly inside **Settings → Help** in both the Linux GTK 4 and Flutter versions.
  - Added multi-language `README.md` (`docs/README.*.md`), multi-language Changelogs (`docs/CHANGELOG.*.md`), and explicit **Privacy** notice (no automatic telemetry; error/crash reports are optional).
- **CI/CD & Packaging Workflows:**
  - Added `.github/workflows/build-windows.yml` (MSYS2 UCRT64 + GTK 4 + PyInstaller) and `.github/workflows/build-flutter.yml` (Android APK, Windows ZIP, and iOS app).
- **Cross-Platform Logging:**
  - Updated `coincalc/logger.py` to use `tempfile.gettempdir()` for temporary session logs on both Linux and Windows.

## [0.2.0] - 2026-12-14

### Added
- **Error Reporting & Diagnostics:**
  - Structured error codes (`CC-NET-001`, `CC-HIST-002`, `CC-SRC-003`, `CC-UI-004`) displayed in the status bar when an operation fails.
  - **Report error** button and dialog displaying the error code, technical summary, and an optional **reply email** field.
  - Automatic `mailto:36236888+TebaldiMaster@users.noreply.github.com` report generation including system info, active source/currencies, optional reply address, and recent session logs.
- **Session & Persistent Logging:**
  - Temporary session logger (`/tmp/coincalc-session.log` + in-memory ring buffer) with `sys.excepthook` and `threading.excepthook` crash capture.
  - New **Save logs after exit** (`persist_logs`) toggle in **Settings → General** (disabled by default) to preserve logs across sessions in `data/coincalc.log`.
- **Feedback & Updates in Settings → Help:**
  - **Send feedback** expandable form with multi-line text input and direct `mailto:` submission.
  - **Check for updates** button and `updater.py` module prepared for GitHub Releases, APT (`.deb`), and Flathub (`/.flatpak-info` detection).
  - **Update automatically** (`auto_update`) toggle in **Settings → General**.
- **Translations & Tests:**
  - Full translations for all new features across all 6 supported languages (`pt_BR`, `en`, `es`, `de`, `fr`, `ja`).
  - Unit tests covering `mailto:` URI generation, session log embedding, reply email inclusion, and update checker state.

## [0.1.0] - 2026-12-14

### Added
- **Core Native Zorin OS / GNOME UI (GTK 4 + Libadwaita):**
  - Native Adwaita window with automatic startup rate fetching, manual refresh (`Ctrl+R`), and offline JSON rate cache with last-updated timestamp and offline badge.
  - Multi-column currency converter supporting 2 to 4 simultaneous currencies with animated column addition (`+`), removal (`×`), bidirectional editing, adjacent currency swap (`⇄`), and persistence of last-used currencies.
  - Searchable currency selector by code, name, or country with flag icons, unit rate display (`1 A = X B`), 1-click value copy, and 1-click formatted summary copy.
- **Exchange Rate Providers:**
  - **Wise** (with **With tax** checkbox to simulate final received amount including Wise fee and estimated IOF vs. pure mid-market rate).
  - **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (ECB)**, **Banco Central do Brasil (PTAX)**, and **Open ExchangeRate-API**.
- **Calculator Input & Keypad:**
  - Safe math expression evaluator (`+`, `-`, `*`, `/`, `()`, `%`) directly inside currency inputs with live result preview.
  - Expandable/collapsible on-screen calculator keypad (`Ctrl+T`).
- **Simple & Advanced Modes:**
  - **Simple Mode** for clean currency conversion; automatically restores original window size when returning from Advanced Mode.
  - **Advanced Mode** (`Ctrl+M`) with a Cairo historical chart (default 1 week; dropdown for Day, Week, Month, Year, Decade; unsupported timeframes disabled per provider), Min/Max/Variation (`%`) stats, and hover tooltips. Automatically disabled when more than 2 currencies are displayed.
- **Settings (`Ctrl+,` / `Ctrl+S`):**
  - **General:** Decimal places (2 to 10), display mode, and 6 languages (Português Brasil, English, Español, Deutsch, Français, 日本語).
  - **Appearance:** System/Light/Dark theme, accent color presets + custom color picker, and Auto/Custom font color picker.
  - **Help:** **About** section (icon, name, version, developer credits) and expandable **Shortcuts** reference.
- **Desktop Integration:**
  - Custom vector icon (`coincalc.svg`) and `.desktop` launchers for the Zorin OS application menu and Desktop.
