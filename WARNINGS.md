# Platform Warnings (`WARNINGS.md`)

> Non-implementable platform and operating-system restrictions are tracked here rather than in [`MISSING_FEATURES.md`](MISSING_FEATURES.md).

- **Android (`.apk`):** Outside Google Play, Android security restricts silent background APK replacement without user confirmation in the system package installer. On the first update attempt, **CoinCalc** guides you to *Install unknown apps* permission and launches the `.apk` installer directly.
- **iOS (`.ipa` Sideload):** Apple's iOS sandbox prohibits programmatic self-installation of `.ipa` bundles outside the App Store. When an update is detected, **CoinCalc** opens a guided tutorial (*AltStore* / *SideStore* / *Sideloadly*) pointing to GitHub Releases. *(Free Apple IDs require re-signing every 7 days.)*
- **macOS (`.dmg`) & Portable Windows (`.zip`):** Instead of silent in-place package replacement (`flatpak update` on Linux Flatpak), desktop `.dmg` and portable `.zip` builds open the GitHub Release download page. On macOS first launch with ad-hoc signing, Right-click → **Open** (or run `xattr -cr /Applications/coincalc.app`) if blocked by Gatekeeper.
