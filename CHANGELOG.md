# Changelog

All notable changes to **CoinCalc** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## Warnings

> Non-implementable operating-system restrictions tracked in [`WARNINGS.md`](WARNINGS.md):
- **Android (`.apk`):** Silent background APK replacement without system package-installer confirmation is restricted by Android outside Google Play; on first update, CoinCalc guides unknown-sources permission and opens the `.apk` installer directly.
- **iOS (`.ipa` Sideload):** Apple's sandbox prohibits programmatic `.ipa` installation outside the App Store; CoinCalc displays a guided sideload tutorial (`AltStore` / `SideStore` / `Sideloadly`, with 7-day re-signing for free accounts) pointing to GitHub Releases.
- **macOS (`.dmg`) & Portable Windows (`.zip`):** Opens GitHub Releases for manual download rather than silent background package replacement (`flatpak update` on Linux Flatpak). On first macOS launch, allow the app in **System Settings → Privacy & Security → Open Anyway**.

## [0.5.3] - 2026-12-23

### Features

- **Exchange and Pay modes:** Pay estimates a purchase abroad for the card chosen in each currency. The total has a **?** that lists the quote, the issuer's markup, taxes, benefits, sources, dates, and anything that is missing.
- **Purchase date:** in Pay, enter when the purchase was made. The app uses the rate, the tariff, and the taxes recorded for that day, shows the date of the rate, and asks for your own rate when there is no history. The date goes back to today when you close the app.
- **Card tariff catalog:** covers 62 markets and 38 currencies, comes inside the app, and works offline. Where a tariff is unknown, the app shows a subtotal and accepts your own values.
- **Update preferences:** choose when to update quotes and card tariffs, for every card, a currency, or one card. You can review, cancel, and restore an earlier copy of the catalog.
- **Catalog download:** choose between getting only what changed (default), only the currencies in use, or the full catalog.
- **Wise privacy:** the amount you type is sent to Wise only in Exchange with **With tax** on. You can ask to be prompted first or never send it.
- **Privacy policy** in the app, below the license, in six languages.

### Improvements and fixes

- Wise is no longer used as an automatic fallback source.
- Wise fees now show only taxes that Wise says it charges, and include the tax that its quote leaves out for AED, INR, MXN, and PHP.
- When a source fails, the app says which one and why, and offers to retry, use the last valid data, or continue offline.
- **Help** has three blocks: navigation, updates and diagnostics (moved from General), and information about the app. The **?** of the main screen also opens **About**.
- When a column goes from crypto back to fiat and USD is already in use, the app picks another free currency at random instead of repeating USD.
- **Linux, Windows, iOS and macOS:** a second column switched to crypto gets another cryptocurrency instead of repeating BTC.
- The **fx** button copies the formula with its result and the currency code, such as `10+5 USD = 15 USD`. In General, under App behavior, you can choose the code on both sides, in each term, or the formula only.
- **Android, iOS and macOS:** **Update automatically** is dimmed until the app is in the official stores. Checking for updates still works, manually and on start.
- **Payment and Wise help:** each cost now shows the amount it applies to, and the help adds up the parts to the total. Taxes show their source, the date they took effect and when they were checked. Where CoinCalc adds a tax to the Wise fee, the fee and the tax appear separately.
- **Pay:** the line below the amount now shows only the parts of the total, each with an abbreviation, such as **FX**, **FEE** and **IOF**. Their meaning, the rate, its source, its date and the notices are in the **?** of the currency.
- **Small crypto amounts:** when the amount is below the decimal places you chose, the unit changes to the smallest one, such as **sat** for Bitcoin. It goes back to your unit when the amount fits. You can turn this off in the app behavior settings.
- **Android, Windows, iOS and macOS:** the ten fiat currencies that only Linux had are now available: CZK, HUF, ILS, AED, SAR, TWD, THB, IDR, MYR, and PHP. All apps have the same 38.
- **Currency names** now appear in Spanish, German, French, and Japanese, and the search finds them.
- **Windows and macOS:** the calculator keys keep their height in wide windows, so the whole keypad fits on the screen.
- **Windows, macOS and iOS:** the currencies have their flags on Windows, and the currency cards look like the ones on Linux and Android.
- **Windows:** the wallet area (quote source and transaction type) now looks like the one on Linux and Android.
- **Linux (Flatpak):** the desktop shortcut is now really created. The package can access the desktop folder for this.
- **Android:** the amounts no longer go blank when you add or remove a currency.
- **Android and iOS:** opening the chart now scrolls down to it, upright and sideways.
- **Windows:** the app now brings the Visual C++ libraries and the root certificates it needs. On a newly installed Windows it did not open, or opened without updating the card tariffs.
- **Windows:** the source bar and the currency boxes are no longer cut off in medium-width windows.
- **Linux:** the app recognizes a CoinCalc shortcut on the desktop under any spelling, such as **COIN calc** or **coin_calc**, and hides the button that creates one.
- The calculation for all platforms runs in the shared Rust core (C ABI 1.2).

## [0.5.2.1] - 2026-12-18

### Technical migration

- The shared Rust core exposes versioned C ABI 1.1. Linux uses GTK and Python, Android uses Jetpack Compose and Kotlin, and Windows, macOS and iOS use Flutter and Dart. The exchange and payment controls are planned for v0.5.3.
- The release checker filters by operating system, channel and compatible package. Stable releases are checked by default. Release notes open a feedback form with the platform, version, revision and build commit already filled in.
- Official distribution of v0.5.2.1 for macOS and iOS is pending. For v0.5.2.1, use the installation instructions and SHA-256 checksums on the linked release pages. [Linux](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.5.2.1-r1) · [Android](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.5.2.1-r1) · [Windows](https://github.com/TebaldiMaster/CoinCalc/releases/tag/windows-v0.5.2.1-r1).

## [0.5.2] - 2026-12-16

### Features Implemented
- **All Platforms:**
  - **Dynamic Local Wise Taxes & Live Dual Deduction:** Replaced hardcoded tax abbreviations with currency-pair local acronyms (`IOF`, `GST / TCS`, `BSMV`, `Wise fee/tax`), live origin + destination currency deduction updated automatically while typing or swapping currencies (`⇄`), responsive line wrapping, and an inline `?` explainer pop-up showing local name, translation, and summary.
  - **3-Action Card Copy Bar (Result, `𝑓𝑥` Formula, Summary):** Added a compact stylized **`𝑓𝑥` Copy formula** button alongside **Copy result** (evaluates math expressions before copying) and **Copy summary + source**, plus mobile timed toast/snackbar notifications (`Result copied successfully`, `Formula copied successfully`, `Summary + source copied successfully`).
  - **In-Card 10-Color Chart Line Picker:** Added an expandable **Custom color** selector inside the second currency card (visible only when Charts mode is active) with strictly 10 distinct colors (7 accent presets + dark graphite, light gray, and white), decoupled from the UI accent color and preventing duplicate color selection.
  - **Separate Chart Provider Sync & Cascade Fallback:** Changed **Chart auto-fallback source** from a toggle switch to a **Manual / Automatic** dropdown, added an explicit **Sync chart source with quotes** setting plus a first-switch prompt from the bottom **Chart source** dropdown, enabled union period unlocking in Automatic mode with nearest-period cascade before switching providers, and added a dedicated **Quotes** / **Chart source** selector inside the Charts panel.
  - **Modal `?` Help Pop-up & Duplicate Currency Dimming:** Converted the `?` button into a modal Help pop-up containing an expandable **Shortcuts** drawer, and dimmed/disabled already-active currencies in secondary pickers to avoid duplicate rows.
  - **Dependent 7-Day Log Auto-Deletion & Direct Formspree Reporting:** Added a nested **Delete logs after 7 days** toggle (enabled by default, dimmed when saving logs is disabled) and migrated all error, crash, and feedback forms to direct Formspree dispatch (`https://formspree.io/f/xbgykaap`), replacing every `mailto:` flow.
- **Desktop:**
  - **Linux (GTK 4):** Added first-launch **Desktop shortcut** prompt, optional dynamic header shortcut icon (`create_desktop_shortcut`), and **Appearance** visibility toggle (`desktop_shortcut.py`).
  - **Windows (GTK 4 & Flutter):** Added runtime Desktop `.lnk` detection & creation button with Inno Setup Desktop shortcut option preserved.
  - **macOS (Flutter):** Added `~/Desktop/CoinCalc.app` symlink detection & creation toggle alongside `.dmg` `/Applications` staging support.
- **Mobile:**
  - **All Mobile:** Added **landscape dual-column paired cards** (`2×2` side-by-side layout on wide/landscape viewports), automatic smooth scroll to bring the chart into view when opening Charts mode, and a responsive compact **Sources** header pop-up when portrait width is narrow.
  - **Android (Kotlin):** Closed remaining cross-platform parity gaps by adding the **free RGB/HSV color picker** with automatic WCAG contrast, **physical keyboard shortcuts** (`Ctrl+R`, `Ctrl+G`, `Ctrl+H`, `Ctrl+0`, `Ctrl+S`/`Ctrl+,`, `Ctrl++`/`Ctrl+-`), and **post-crash next-launch reporting prompt** (`CC-CRASH-001`).
  - **iOS (Flutter):** Closed **free RGB/HSV color picker** with automatic WCAG contrast and global unhandled-error crash capture parity (`FlutterError.onError` / `PlatformDispatcher.onError`).

### Improvements & UX
- **All Platforms:**
  - **Standardized Update & Changelog Pop-ups:** Startup **Update available** pop-ups display a compact formatted diff with **clickable links** (excluding `Warnings`), a collapsible **See all** toggle, and an adaptive action row (`Cancel | Remind later | Update now`); Settings **View changes** shows only missed versions, while **Changelog** shows the full history topped by `Warnings`; Settings feedback section shows `<= 4` short update bullets; replaced Portuguese and Spanish *"Auto-switch quote source"* phrasing to clearly distinguish quote provider from typography.
  - **Manual Chart Source Behavior:** Fixed Automatic chart fallback blocking timeframe selection by unlocking the union of timeframes supported across category providers.

### Bug Fixes
- **All Platforms:**
  - Fixed Wise tax lines failing to appear or recalculate immediately after `⇄` column swaps.
  - Fixed UI accent color overriding chart line colors instead of using the currency card's independent chart color setting.
  - Fixed narrow mobile top bars clipping the `?` Help and Chart buttons under long provider names.

### Security & Privacy
- **All Platforms:**
  - **Unified Error Code Catalog (`CC-*`):** Added structured codes (`CC-CRASH-001`, `CC-NET-001`, `CC-HIST-002`, `CC-SRC-003`, `CC-UI-004`, `CC-CALC-004`, `CC-VAL-005`, `CC-UPD-006`, `CC-IO-007`, `CC-CLIP-008`, `CC-ERR-000`), automatic log/token/email redaction, optional collapsible user-context field, anonymous Formspree submission support, and a nested prompt offering **GitHub Issues** (external browser/app) on Formspree failures where **Cancel** closes both dialogs.

### Documentation & CI/CD
- **All Platforms & Website & CI:**
  - Added [`WARNINGS.md`](WARNINGS.md) and [`ERRORS_GUIDE.md`](ERRORS_GUIDE.md), resolved every implementable item in [`MISSING_FEATURES.md`](MISSING_FEATURES.md), updated [`site/`](site/index.html) CSP & feedback form to direct Formspree POST + bug error-code pre-detection + GitHub Issue fallback modal, and added an `/Applications` drag-and-drop symlink to the macOS `.dmg` CI workflow.

## [0.5.1] - 2026-12-16

### Features Implemented
- **All Platforms:**
  - **New Chart Periods (`15d`, `3m`, `6m`):** Added **15 days**, **Quarter (`3m`)**, and **Semester (`6m`)** across all compatible providers and 6 languages (`1h → 24h → Week → 15 days → Month → Quarter → Semester → Year → Decade → 15y → 20y → 30y → Custom`).
  - **Unified Charts Icon & Retractable `?` Help Panel:** Replaced the *"Simple / Advanced"* text toggle with Android's **chart icon** and *"Show charts"* tooltip (renaming *"Advanced"* mode to **Charts** across all 6 languages), and added a **`?` Help** toggle button between Charts and Settings expanding a retractable **Shortcuts** panel directly below. *(Interactive Help tutorials tracked on the roadmap.)*
- **Desktop:**
  - **Linux (GTK 4) & Windows / macOS (Flutter Desktop):**
    - Added desktop keyboard shortcuts `Ctrl+G` (toggle Charts) and `Ctrl+H` (toggle `?` Help).
    - Removed the top-bar calculator button and placed the calculator icon **inside** the focused currency input (`Manual` default opens on icon click or `Ctrl+T`; `Automatic` opens on field focus and collapses on outside click), adding a bottom **`Collapse ↑`** button below the keypad.

### Improvements & UX
- **All Platforms:**
  - **Year Default Period & Unified Calculator Behavior:** Changed the first-run default chart timeframe from `Week` to **`Year` (`year`)** and unified *"Calculator behavior"* under **Settings → General → App behavior** across Desktop and Mobile.
  - **Reorganized Settings Tabs & Clear Custom Color Labels:** Split **General** into **App behavior**, **Sources and Charts** (*Fontes de cotação e gráficos* / *Fuentes de cotización y gráficos*), and **Updates and diagnostics**; split **Appearance** into **Display behavior** (*Language → Date format → Time format → Default display mode → Currency display → Decimal places → Interface zoom %*) and **Colors and themes** (resolving duplicate *"Custom color"* labels into **Custom accent color** and **Custom font color**).
  - **Standardized Multi-Language Changelogs:** Aligned all 5 translated Changelogs (`pt_BR`, `es`, `de`, `fr`, `ja`) 1:1 with the English structural template (`coincalc-linux-changelog-standard`) and localized Android Kotlin's in-app Changelog viewer across all 6 languages.
- **Desktop:**
  - **Linux (GTK 4) & Windows / macOS (Flutter):** Stripped the web language bar (`🌐 [...]`) and raw relative Markdown link syntax inside the offline in-app Changelog viewer.

### Bug Fixes
- **All Platforms:**
  - **Yahoo 30-Year Limit Accuracy (`30y`):** Removed unsupported `30y` from **Yahoo Finance** and **Yahoo Crypto** (whose `=X` series only starts in Nov/2003), leaving `30y` cleanly dimmed and disabled on Yahoo/Wise under Option B.

### Performance
- **All Platforms:**
  - **Genuine 30-Year BCB PTAX Slicing (`30y`):** Sliced **BCB PTAX** historical requests into `<= 10`-year windows using `$select=cotacaoVenda,dataHoraCotacao` so every response stays under `2 MB` while rendering a true **30-year span (1996–2026)**.

## [0.5.0] - 2026-12-16

### Features Implemented
- **All Platforms:**
  - **Long-Term Chart Periods (`15y`, `20y`, `30y`) & Custom Date Range:** Added **15 years**, **20 years**, **30 years**, and **Custom range** across Yahoo Finance, Yahoo Crypto, Frankfurter (since 1999), BCB PTAX (`$top=15000`), Bank of Canada, and Binance while preserving Wise bridge charts and keeping unsupported periods dimmed & disabled in the menu (Option B).
  - **Manual/Auto Chart Source Fallback & Smart Dropdown:** Added **Chart auto-fallback source** in **Settings → General** (defaulting to **Manual**); when a chart lacks data in Manual mode, CoinCalc probes free compatible providers and shows an opaque dropdown listing only sources with available history (keeping Wise quote/fee settings intact).
  - **Global Locale-Aware Date & Time Formatting:** Status timestamps, chart X-axis/tooltips, date pickers, and session logs adapt dynamically to the active language and new **Appearance** selectors (**Date format**: `Auto`, `European DD/MM/YYYY`, `American MM/DD/YYYY`; **Time format**: `Auto`, `24-hour`, `12-hour AM/PM`).
- **Desktop:**
  - **Linux (GTK 4), Windows & macOS (Flutter):** Provided masked custom date text boxes with drawn `/` slashes (`DD/MM/YYYY` / `MM/DD/YYYY`) synchronized with a built-in calendar popover.
- **Mobile:**
  - **Android (Kotlin) & iOS (Flutter):** Opened native system date-picker dialogs for custom range selection.

### Improvements & UX
- **All Platforms:**
  - **Strict Custom Date Validation & Appearance Ordering:** Inverting `Start Date < End Date` displays a theme-aware red inline error notice with a thin border; restricted `auto_fallback_source` strictly to quote conversions only; moved **Currency display** to the **1st option** in **Settings → Appearance** across GTK 4, Flutter, and Android Kotlin.

## [0.4.4.1] - 2026-12-15 (Android)

### Improvements & UX
- **Mobile:**
  - **Android (Kotlin):** Redesigned the **About** pop-up links (`Official Website`, `GitHub`, `Flathub`, and expandable `Other platforms`) as tightly grouped, lightweight rounded boxes (`16.dp` outer / `6.dp` inner corners, `3.dp` spacing) with a cleanly contrasted surface tint (`#242A38` on dark / `#E7ECF5` on light). *(Linux and iOS stay on `0.4.4`; Windows and macOS stay on `0.4.3.2`.)*

### Bug Fixes
- **Mobile:**
  - **Android (Kotlin):** Set `opaqueSurface` for `surfaceContainer*` in the Glass theme `colorScheme` and explicit opaque `containerColor` (`tonalElevation = 0.dp`) on all 9 Android `DropdownMenu` popups (Advanced Mode chart period selector, header currency-source selector, and all Settings dropdowns), eliminating translucent dropdowns while keeping Glass cards frosted.

## [0.4.4] - 2026-12-15 (Linux, Android & iOS)

### Features Implemented
- **Desktop:**
  - **Linux (GTK 4):** Added **Keep automatic contrast** toggle in **Appearance** (enabled by default), automatically adapting card surfaces, entry/button borders, muted text, and foreground contrast (`WCAG >= 4.2:1`) for custom light/dark backgrounds.
- **Mobile:**
  - **Android (Kotlin):** Added **Keep automatic contrast** toggle in **Appearance** (enabled by default) enforcing readable `WCAG >= 4.2:1` foreground and border contrast across Glass/custom backgrounds.

### Improvements & UX
- **Desktop:**
  - **Linux (GTK 4):** Rendered Changelog Markdown headings, bold/italic, inline code, bullet lists, and links cleanly with Pango markup, replaced the auto-highlighting License view with a non-preselected scrollable `Gtk.TextView`, and disabled selection-accent blue tinting on the collapsible **Other platforms** row in About so it matches the neutral list palette.
- **Mobile:**
  - **Android (Kotlin) & iOS (Flutter):** Changed the mobile keypad **Collapse** button icon to point upward (`↑`). *(Isolated `v0.4.4` releases for Linux, Android, and iOS; Windows and macOS remain on `0.4.3.2`.)*

### Bug Fixes
- **Mobile:**
  - **Android (Kotlin):** Restored Android's **About** modal `AlertDialog` (matching License & Changelog) using raster PNG `R.drawable.ic_launcher_fg`, preventing the Compose adaptive-icon XML crash.

## [0.4.3.2] - 2026-12-15

### Features Implemented
- **All Platforms:**
  - **Up-to-Date Notification:** Added an explicit notification displaying the current version number when already up to date.
- **Mobile:**
  - **Android (Kotlin) & iOS (Flutter):** Added a bottom **Collapse** button inside the calculator keypad with background tap-outside dismissal outside input fields, plus a dedicated in-app **About** page featuring a top bar back arrow (`←`) alongside Website, GitHub, Flathub, and collapsible Other Platforms links.

### Improvements & UX
- **All Platforms:**
  - **Clearer Auto-Switch Source Labels (PT-BR & ES):** Updated `auto_fallback` in Portuguese to **"Trocar fonte de cotação automaticamente"** and Spanish to **"Cambiar fuente de cotización automáticamente"** so quote source switching is never confused with font color settings (French unchanged).
  - **Update Checker Resilience:** Added direct GitHub Releases web-redirect fallback to avoid API rate-limit false errors.
- **Desktop:**
  - **Windows & macOS (Flutter):** Updated `buildTheme` so custom font colors tint icons and secondary labels alongside text.
- **Mobile:**
  - **Android (Kotlin):** Provided `LocalContentColor` across Android's root `Scaffold` and translucent surfaces so the swap arrow (`⇄`), *"With tax (Wise)"*, and top-bar icons always honor the theme/custom font color, and enforced **100% opaque** Settings panels.
  - **iOS (Flutter):** Tinted icons and secondary labels with custom font colors via `buildTheme`.

### Bug Fixes
- **Desktop:**
  - **Linux (GTK 4):** Triggered Advanced Mode chart refreshes when swapping adjacent currencies (`⇄`).
  - **Windows & macOS (Flutter):** Fixed `getPairRate()` and swap handlers so swapping adjacent currencies keeps the top amount fixed, swaps scale selectors, immediately recalculates lower fields, and refreshes Wise fees.
- **Mobile:**
  - **Android (Kotlin) & iOS (Flutter):** Fixed `getPairRate()` and swap (`⇄`) handlers so swapping preserves the top amount, swaps scale selectors, immediately recalculates lower fields, and refreshes Wise fees.

## [0.4.3.1] - 2026-12-15

### Features Implemented
- **All Platforms:**
  - **About Official Website & Dynamic Other Platforms Menu:** Added clickable **Official Website** link (`https://tebaldimaster.github.io/CoinCalc/`) directly above GitHub, and replaced the generic `Mobile` item with a collapsible **Other platforms** menu displaying only the other builds (e.g., Linux hides `Linux` and lists `Android`, `iOS`, `macOS`, `Windows`; Android hides `Android` and lists `Linux`, `iOS`, `macOS`, `Windows`), each linking directly to the official downloads page.

### Improvements & UX
- **Desktop:**
  - **Linux (GTK 4):** Added extra bottom padding and automatic dynamic height expand/retract when opening or closing **Other platforms** in the About window.

## [0.4.3] - 2026-12-15

### Features Implemented
- **All Platforms:**
  - **Unified Desktop App Icon:** Rendered desktop [`assets/coincalc.svg`](assets/coincalc.svg) into `.png`, `.ico`, and Android adaptive `mipmap-*` assets across **Linux**, **Windows** (GTK 4 & Flutter / Inno Setup `.exe`), **macOS**, **Android**, and **iOS**.
  - **Currency Display Format & Custom Background Color:** Changed default currency display format to **Code — Name** (e.g., `USD — US Dollar`), configurable in **Appearance** (*Code only*, *Code & name*, *Name only*), alongside customizable **Background color** (`Auto / Custom`).
  - **Startup Update Popup & Auto-Update Recovery:** Added startup update alert (**Update now**, **Remind me later**, **Cancel**), Settings update invite (`current → latest`, one-sentence summary, **View changes**), and auto-update failure dialogs (**Report error**, **Try again**).
- **Desktop:**
  - **Windows & macOS (Flutter):** Added `bcb`, `boc`, `kraken`, and `yahoo_crypto` history + interactive tooltips in Flutter charts.
- **Mobile:**
  - **Android (Kotlin):**
    - Shipped **Glass** default dark theme inspired by Semifusa Android Player with ambient glow orbs, frosted translucent cards, and tabbed Settings (**General**, **Appearance**, **Help**).
    - Implemented **Advanced Mode + interactive Canvas historical charts** (touch/drag tooltip, `Min`/`Max`/`Var %`, disabled unsupported timeframes), full 28 fiat + 13 crypto list with search, swap buttons, copy value & summary actions, unit rates, offline cache, session logs, and all fiat/crypto providers (`Yahoo`, `AwesomeAPI`, `BCB`, `BoC`, `Kraken`).
    - Added mobile-only option in **Settings → Appearance** (`Internal calculator` default suppressing OS keyboard directly below the active field vs. `Numeric keyboard with symbols`), crisp currency selector button borders, and guided unknown-sources permission flow + `.apk` installer.
  - **iOS (Flutter):** Added mobile-only **Internal calculator (default) vs. Numeric keyboard with symbols** option in **Settings → Appearance**, crisp visible currency selector borders, `bcb`/`boc`/`kraken`/`yahoo_crypto` historical charts + interactive tooltips, and guided iOS sideload update tutorial.

### Improvements & UX
- **All Platforms:**
  - **Fiat-Only `+` Addition:** Pressing `+` never automatically adds crypto; uncalculable auto-added fiat currencies swap cleanly to a calculable fiat currency.

### Security & Privacy
- **All Platforms:**
  - **OWASP Security Hardening:** Enforced private `0o600` user session logs (removed `/tmp` logging), strict `#RRGGBB` CSS hex validation, AST recursion depth and exponent caps, HTTPS-only + redirect/`2 MB` payload guards, and CRLF sanitization in `reply_email`.
- **Mobile:**
  - **Android (Kotlin):** Added R8 minification, `allowBackup="false"`, `usesCleartextTraffic="false"`, and `network_security_config.xml`.

### Documentation & CI/CD
- **All Platforms & Website & CI:** Added `MISSING_FEATURES.md` cross-platform parity tracker and hardened GitHub Release asset uploads with retry loops.

## [0.4.2] - 2026-12-14

### Features Implemented
- **Desktop:**
  - **Linux (GTK 4) & Windows / macOS (Flutter):** Added **Kraken** historical OHLC chart fetching (`day`, `week`, `month`, `year`) and **`Hour (1h)`** chart timeframe across providers.
  - **Linux (GTK 4):** Added internal Core Features regression checklist, headless Xvfb screenshot capture ([`tests/capture_screenshots.py`](tests/capture_screenshots.py)), and the `coincalc-verify` skill to validate functional and visual integrity across updates.

### Bug Fixes
- **All Platforms:**
  - **Wise Small-Amount & Tax Deduction Fix:** Retried per-target `fetch_wise_rates` calls with `1000.0` when entered values are below Wise's minimum transfer threshold (e.g., `1.0` or `sat` fractions) instead of falsely triggering `auto_fallback_source`; restored and enhanced the Wise **"With Tax"** deduction description on a dedicated line below converted values showing both **deducted fee amount and percentage** (`-symbol value (-pct%)`); fixed operator precedence in `fetch_combined_rates` when validating mixed Fiat + Crypto rates.
- **Desktop:**
  - **Linux (GTK 4) & Windows / macOS (Flutter):**
    - Fixed **CoinGecko** & **Binance** history for **Fiat → Crypto** pairs (`USD -> BTC`, `BRL -> PEARL`, etc.) via automatic inversion, fixed **Yahoo Finance (Crypto)** for non-USD fiat pairs (`BTC -> BRL`, `USD -> BTC`) by bridging `{CRYPTO}-USD` with `USD{FIAT}=X`, and enabled automatic chart-source fallback when `auto_fallback_source` is active (e.g., `PEARL -> BRL` falls back to CoinGecko).
    - Updated **`Day (24h)`** (`day`) using `range=2d` and anchoring `1h`/`24h` cutoffs to the latest available market timestamp so forex rollover pauses do not trigger `CC-HIST-002`; added crypto-to-crypto timestamp alignment, finite-value sanitization in Cairo, and response-type guards in Binance/Kraken/CoinGecko.
    - Chart history failures open a dedicated `CC-HIST-002` error dialog clarifying that only chart history failed while live conversion rates remain active; synced period dropdown sensitivity/dimming on source/currency changes and popover open without oscillation; switching Crypto → Fiat into `USD → USD` in Advanced Mode collapses cleanly back to Simple Mode without `CC-HIST-002`.
  - **Linux (GTK 4):** Eliminated the GTK 4 `ScrolledWindow`/`Revealer`/`DrawingArea` layout-oscillation RAM freeze loop when collapsing Advanced Mode with crypto columns (`NEVER` horizontal scroll policy, ellipsized rate label, immediate collapse, scale-aware base height), and ensured clean window expand/retract for both **Calculator Keypad** (`Ctrl+T`) and **Advanced Mode** (`Ctrl+M`).

## [0.4.1] - 2026-12-14

### Features Implemented
- **All Platforms:**
  - **In-App Changelog Viewer & Unified Help Menu (`Settings → Help`):** Added a **Changelog** option inside **Settings → Help** across all 6 languages (`pt_BR`, `en`, `es`, `de`, `fr`, `ja`), made **About** clickable opening a dedicated dialog, and grouped all Help options (**About**, **Shortcuts**, **Send feedback**, **Check for updates**, **License**, **Changelog**) together cleanly.
  - **Split Update Preferences & Automatic Source Fallback (`Settings → General`):** Separated **Check for updates automatically** (`auto_check_updates`) from **Update automatically** (`auto_update`, disabled until auto-checking is enabled), and enabled **Automatic source fallback** (`auto_fallback_source`, ON by default) to auto-switch compatible fiat/crypto providers (e.g., CoinGecko for `PEARL`).
- **Desktop:**
  - **Linux (GTK 4) & Windows / macOS (Flutter):** Grouped the `[Fiat | Crypto]` switch and active source dropdown inside a unified rounded pill container (`window.py` & `home_screen.dart`).
- **Mobile:**
  - **Android (Kotlin):** Initial **Android Native Port** (`android_kotlin/`) built with Kotlin + Jetpack Compose / Material You dynamic system colors, grouped `[Fiat | Crypto] + Source` pill, 2–4 currency cards, sub-unit scale selectors, math expression evaluator, and `mailto:` error reporting.

### Bug Fixes
- **All Platforms:**
  - **Currency Switching & Missing Rate Error Window:** Synced the active source view (`Fiat` / `Crypto`), cleared stale sub-unit scales, recalculated immediately when switching currencies, and opened `CC-SRC-003` / `CC-NET-001` error dialogs whenever a rate cannot be computed.

### Documentation & CI/CD
- **Mobile & Website & CI:** Added `.github/workflows/build-android-kotlin.yml` for automated Android APK builds.

## [0.4.0] - 2026-12-14

### Features Implemented
- **Desktop:**
  - **Linux (GTK 4) & Windows (Flutter):**
    - **Cryptocurrencies & Stablecoins:** Added 12 established cryptocurrencies & stablecoins (`BTC`, `ETH`, `SOL`, `BNB`, `XRP`, `ADA`, `LTC`, `LINK`, `USDT`, `USDC`, `DAI`, `EURC`) plus **Pearl (`PEARL`)**, crypto providers (**CoinGecko**, **Binance**, **Kraken**, **Yahoo Finance (Crypto)**) running simultaneously with fiat providers, column **Fiat | Crypto** filter switches, and sub-unit scale selectors (`BTC / mBTC / sat`, `ETH / mETH / Gwei`, `SOL / mSOL / lamport`, `LTC / mLTC / litoshi`).
    - **Zoom & Responsive Scaling:** Added `Ctrl + Scroll` zoom (`75%`, `90%`, `100%`, `115%`, `130%`, `150%`), `Ctrl+0` reset, custom percentage control in **Settings → Appearance**, **Shortcuts** entry, dynamic window scaling when resizing or maximizing, and ~4–5 pt larger live math expression preview.

## [0.3.1] - 2026-12-14

### Features Implemented
- **Desktop:**
  - **Linux (GTK 4) & Windows (Flutter):** Renamed `Banco Central (PTAX)` to **Banco Central do Brasil (PTAX)**, added **Bank of Canada** (`boc`) Valet API daily rates and historical charts (`week`, `month`, `year`, `decade`), made **Tebaldi** a clickable hyperlink to `https://github.com/TebaldiMaster` in About, and added visible **GitHub**, **Flathub**, and **Mobile (APK / iOS)** slots.

### Bug Fixes
- **Desktop:**
  - **Linux (GTK 4) & Windows (Flutter):** Toggling Wise **With tax** off/on keeps the 1st currency block fixed as the reference and recalculates blocks 2 through N only.

## [0.3.0] - 2026-12-14

### Features Implemented
- **All Platforms:** Added MIT [LICENSE](LICENSE), interactive **License** viewer in **Settings → Help**, and explicit **Privacy** notice (no automatic telemetry; optional error/crash reports).
- **Desktop (Windows) & Mobile (Android & iOS):** Added **Flutter Multi-Platform App** (`flutter_app/`, Material 3) with full feature parity: responsive columns/cards (2–4 currencies), bidirectional editing, 6 providers (with Wise tax toggle), math evaluator, keypad, `fl_chart` historical charts, 6 languages, offline cache, `mailto:` error reporting, and session/persistent logging.

### Improvements & UX
- **Desktop:**
  - **Linux (GTK 4) & Windows:** Updated `coincalc/logger.py` to use `tempfile.gettempdir()` for cross-platform temporary session logs.

### Documentation & CI/CD
- **All Platforms & Website & CI:** Added multi-language `README.md` (`docs/README.*.md`), multi-language Changelogs (`docs/CHANGELOG.*.md`), and `.github/workflows/build-windows.yml` + `.github/workflows/build-flutter.yml`.

## [0.2.0] - 2026-12-14

### Features Implemented
- **Desktop:**
  - **Linux (GTK 4):**
    - **Error Reporting & Diagnostics:** Added structured error codes (`CC-NET-001`, `CC-HIST-002`, `CC-SRC-003`, `CC-UI-004`), **Report error** dialog with optional reply email, and automatic email body generation including system info, active source/currencies, optional reply address, and recent session logs.
    - **Session & Persistent Logging:** Added temporary session logger (`/tmp/coincalc-session.log` + in-memory ring buffer) with `sys.excepthook` and `threading.excepthook` crash capture, plus **Save logs after exit** (`persist_logs`) toggle in **Settings → General** saving to `data/coincalc.log`.
    - **Feedback, Updates, Translations & Tests:** Added expandable **Send feedback** form (`mailto:`), **Check for updates** (`updater.py` for GitHub Releases, APT `.deb`, and Flathub `/.flatpak-info` detection), **Update automatically** (`auto_update`) toggle, full 6-language translations (`pt_BR`, `en`, `es`, `de`, `fr`, `ja`), and unit tests covering `mailto:`, log embedding, reply email, and update states.

## [0.1.0] - 2026-12-14

### Features Implemented
- **Desktop:**
  - **Linux (GTK 4 + Libadwaita):**
    - **Core Native Zorin OS / GNOME UI:** Adwaita window with startup rate fetch, manual refresh (`Ctrl+R`), offline JSON cache with timestamp and offline badge, 2–4 simultaneous currency columns (`+`/`×`, bidirectional editing, `⇄` swap, persistence), searchable selector with flags, unit rates (`1 A = X B`), and 1-click value & summary copy.
    - **Exchange Rate Providers:** Integrated **Wise** (with **With tax** checkbox simulating Wise fee + estimated IOF), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (ECB)**, **Banco Central do Brasil (PTAX)**, and **Open ExchangeRate-API**.
    - **Calculator, Charts & Settings:** Safe inline math evaluator (`+`, `-`, `*`, `/`, `()`, `%`) with live result preview and collapsible keypad (`Ctrl+T`); **Simple Mode** (restoring window size on return) & **Advanced Mode** (`Ctrl+M`) with Cairo historical charts (default 1 week; Day/Week/Month/Year/Decade; disabled per source; Min/Max/Var % stats and hover tooltips; auto-disabled >2 currencies); **Settings** (`Ctrl+,` / `Ctrl+S` with 2–10 decimals, 6 languages, System/Light/Dark themes, accent/font color pickers, About & Shortcuts); custom `coincalc.svg` icon and `.desktop` launchers.
