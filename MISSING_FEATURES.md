# CoinCalc — Missing Features Tracker (Non-Desktop Parity)

> Tracks remaining differences between non-desktop platforms (**Android Kotlin** and **Flutter iOS/macOS/Windows**) and the **Desktop Linux (GTK 4 + Libadwaita)** reference.
> As items are implemented on each platform, they are automatically removed from this file.

## Android Native (`android_kotlin/`)
- **Silent background auto-update without system installer prompt:** For Android OS security, APKs distributed outside Google Play require user permission for unknown sources (guided by CoinCalc on first update) and final confirmation in the system package installer UI.
- **Free-form RGBA color wheel (`ColorWheel`):** Custom accent, font, and background colors use curated high-contrast preset swatches rather than an arbitrary RGB color wheel.
- **Physical keyboard shortcuts (`Ctrl+R`, `Ctrl+G`, `Ctrl+H`, `Ctrl+T`, `Ctrl+0`, `Ctrl+Scroll`):** Mobile relies on touch toolbar controls and the Appearance zoom slider.

## Flutter (`flutter_app/` — iOS, macOS, Windows)
- **Silent in-place auto-update on iOS / macOS / Portable Windows:**
  - **iOS:** Apple's iOS sandbox prohibits third-party apps from programmatically installing `.ipa` files outside the App Store; CoinCalc shows a guided sideload tutorial (`SideStore`/`AltStore`/`Sideloadly`) pointing directly to GitHub Releases.
  - **macOS / Portable Windows:** Opens the GitHub Release page to download the latest `.dmg` or `.exe`/`.zip` package instead of unattended binary replacement (`flatpak update`).
- **Free-form RGBA color wheel (`ColorWheel`):** Custom colors use curated preset swatches rather than a continuous RGBA picker.
- **Desktop-specific `Ctrl+Scroll` / `Gtk.Revealer` gestures:** Standard shortcuts (`Ctrl+R`, `Ctrl+G`, `Ctrl+H`, `Ctrl+T`, `Ctrl+0`, `Ctrl+, / Ctrl+S`) work on desktop Flutter; mobile uses touch controls.

## Linux Native (`coincalc/` — GTK 4)
- No missing features (`flatpak update` runs automatically for Flatpak builds; `.deb`/tarball builds open the GitHub Release page).
