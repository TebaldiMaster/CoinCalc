<div align="center">

🌐 [English](../README.md) | [Português (Brasil)](README.pt-BR.md) | [Español](README.es.md) | **Deutsch** | [Français](README.fr.md) | [日本語](README.ja.md)

<sub>Changelog: [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)</sub>

# CoinCalc

**Währungsrechner mit Wechselkursdiagrammen für Linux, Android, Windows, macOS und iOS.**

[![Version](https://img.shields.io/badge/Version-0.5.3-blue.svg)](CHANGELOG.de.md)
[![Lizenz: MIT](https://img.shields.io/badge/Lizenz-MIT-green.svg)](../LICENSE)
[![Python](https://img.shields.io/badge/Python-3.10%2B-3776AB.svg)](https://www.python.org/)
[![GTK4](https://img.shields.io/badge/GTK-4-4A86CF.svg)](https://gtk.org/)
[![Libadwaita](https://img.shields.io/badge/Libadwaita-1.5%2B-3584E4.svg)](https://gnome.pages.gitlab.gnome.org/libadwaita/)

</div>

---

## Zweck

**CoinCalc** integriert sich nahtlos in Zorin OS und GNOME und bietet schnelle Währungsumrechnungen sowie historische Kursanalysen — inklusive **Wise**-Gebührensimulation, Offline-Cache und umfangreicher Anpassung.

## Hinweise (Warnings)

> Nicht umsetzbare Betriebssystembeschränkungen gemäß [`WARNINGS.md`](../WARNINGS.md):
- **Android (`.apk`):** Außerhalb von Google Play blockiert Android stille APK-Updates ohne System-Installationsdialog; CoinCalc führt zur Berechtigung und startet das `.apk`.
- **iOS (`.ipa` Sideload):** Apples Sandbox verbietet direkte `.ipa`-Installation außerhalb des App Stores; CoinCalc zeigt ein Schritt-für-Schritt-Tutorial (`AltStore` / `SideStore` / `Sideloadly`, Erneuerung alle 7 Tage).
- **macOS (`.dmg`) & Portables Windows (`.zip`):** Öffnet GitHub Releases zum Download statt stiller Ersetzung (`flatpak update` unter Linux Flatpak). Beim ersten Start unter macOS erlauben Sie die App unter **Systemeinstellungen → Datenschutz & Sicherheit → Dennoch öffnen**.

## Veröffentlichungskanäle

Stabile Versionen eignen sich für den täglichen Gebrauch. Experimentelle Versionen sind auf GitHub als „Pre-release“ gekennzeichnet und können Fehler enthalten. Der Kanal wird für jede Plattform getrennt festgelegt.

| Plattform | Stabil | Experimentell |
| --- | --- | --- |
| Linux | [linux-v0.4.4](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.4.4) | [linux-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.5.2.1-r1) |
| Android | [android-v0.4.4.1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.4.4.1) | [android-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.5.2.1-r1) |
| Windows | [v0.4.3.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.4.3.2) | [windows-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/windows-v0.5.2.1-r1) |
| macOS | [v0.4.3.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.4.3.2) | [macos-v0.5.2.1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/macos-v0.5.2.1) |
| iOS | [ios-v0.4.4](https://github.com/TebaldiMaster/CoinCalc/releases/tag/ios-v0.4.4) | [v0.5.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.5.2) |

Die Tabelle enthält auch ältere Pakete. Die Pakete für macOS und iOS werden als `.dmg` und `.ipa` ohne kostenpflichtige Apple-Entwicklersignatur verteilt. Die verlinkten Release-Seiten enthalten Installationshinweise und SHA-256-Prüfsummen.

Der gemeinsame Rust-Kern stellt die versionierte C-ABI 1.2 bereit. Linux nutzt GTK und Python, Android Jetpack Compose und Kotlin. Windows, macOS und iOS nutzen Flutter und Dart. v0.5.3 ergänzt die Modi Wechseln und Zahlen mit einem Katalog der Kartentarife. [Datenschutzerklärung](privacy.de.md). [Entwicklungsbranches und Repository-Struktur](../docs/repository-layout.md).

## Funktionen

- **Mehrwährungsrechner (2 bis 4 Spalten):** Bis zu 4 Währungen gleichzeitig (`+` / `×`), bidirektionale Bearbeitung, benachbartes Tauschen (`⇄`) und Speicherung der zuletzt genutzten Währungen.
- **Simultane Kursquellen (Fiat + Krypto):** **Wise** (inkl. Gebühr/Steuer), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (EZB)**, **Banco Central do Brasil (PTAX)**, **Bank of Canada**, **Open ExchangeRate-API** + **CoinGecko**, **Binance**, **Kraken** und **Yahoo Finance (Crypto)** für 12 Kryptos/Stablecoins + **Pearl (`PEARL`)**, mit Untereinheiten-Skalen (`sat`, `Gwei`, `lamport`, `litoshi`) und automatischem Quellenwechsel.
- **Zoom & Dynamische Skalierung:** `Ctrl + Scroll`, `Ctrl+0`, Prozentwert unter Erscheinungsbild und automatische Fensterskalierung.
- **Integrierter Rechner & 3 Kopier-Aktionen:** Mathematische Ausdrücke (`150 + 45`, `200 * 1.15`, `%`), Rechnersymbol im fokussierten Desktop-Feld (**Manuell** / **Automatisch**), **`Einklappen ↑`** sowie **Ergebnis**, **Formel (`𝑓𝑥`)** und **Zusammenfassung + Quelle** kopieren (inkl. Toast-Meldung mobil).
- **Einfach- & Diagramme-Modus (`Ctrl+G`) & Modale Hilfe (`?` / `Ctrl+H`):** Interaktive **Cairo**-Verlaufsdiagramme (**1h**–**30J**, **Benutzerdefiniert**) mit **Manueller/Automatischer Kaskade**, **getrennter Quellen-Synchronisation**, **10-Farben-Auswahl direkt in der Karte**, Min, Max, Änderung (`%`) und Tooltip.
- **Einstellungen (`Ctrl+,` / `Ctrl+S`):** 2–10 Nachkommastellen, **Glass** (Android)/System/Hell/Dunkel, **freier RGB/HSV-Farbwähler** auf allen Plattformen, **Automatischer Kontrast (`WCAG >= 4.2:1`)**, **Desktop-Verknüpfungsassistent**, **Datums- & Zeitformat**, **`Kürzel — Name`**, 6-sprachiger Changelog & geführte Updates.
- **Diagnose & Feedback:** Einheitlicher Fehlerkatalog [`ERRORS_GUIDE.md`](../ERRORS_GUIDE.md) (`CC-*`), Absturzbericht beim Neustart, automatische 7-Tage-Logbereinigung und direkter **Formspree**-Versand + **GitHub Issues**.

## Technologien

- **Python 3, GTK 4 & Libadwaita + Pango (`PyGObject`), Cairo (`pycairo`), CSS & SVG:** Native Linux-Version, Desktop-Verknüpfung sowie Windows GTK 4 (`PyInstaller`).
- **Dart & Flutter (`flutter/`):** Plattformübergreifende **Material You (Material 3)**-Builds für **Windows**, **iOS** und **macOS** (`fl_chart`, `http`, `shared_preferences`, `url_launcher`).
- **Kotlin & Jetpack Compose (`platforms/android/`):** Native Android-App mit **Glassmorphism**-Design, `Canvas`-Diagrammen, Hardware-Tastenkürzeln, `FileProvider` und R8/ProGuard (`Gradle`).
- **HTML5, CSS3 & JavaScript (`site/`):** Offizielle Website auf GitHub Pages mit direkter **Formspree REST API**.
- **Paketierung & CI/CD:** `.deb`, `.flatpak`, **Inno Setup** (`.exe`), `.ipa`, `.dmg` (`/Applications`-Symlink), SVG/PNG/ICO und **GitHub Actions**.

## Kompatibilität & Systemanforderungen

| Plattform | Betriebssystem & Version | Architektur | Paketformate, Code & UI | Abhängigkeiten & Sicherheit | Speicherplatz & Offline-Modus |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Linux** | Zorin OS 18+, Ubuntu, Debian, Fedora, Arch (X11 / Wayland) | `x86_64` | `.deb`, `.flatpak`, portables `.tar.gz`, Quellcode (`platforms/linux/coincalc/` — **GTK 4 + Libadwaita**, Cairo, einheitliches Icon) | `.flatpak`: GNOME Platform 50 Runtime enthalten; `.deb`/Quellcode: Python 3.10+, GTK 4, Libadwaita 1.5+, PyGObject, `pycairo` · OWASP (`0o600`, AST/`#RRGGBB`) | ~25 MB · Voller Offline-Cache (`rates_cache.json`) |
| **Windows** | Windows 10 / 11 (64-Bit) | `x86_64` | Installer (`-setup.exe`) & Portabel (`.zip`) (`flutter/`), einheitliches Icon | Keine (Flutter integriert; Benutzerinstallation ohne Admin; OWASP HTTPS) | ~30 MB · Offline-Cache |
| **Android** | Android 7.0 Nougat – Android 15 (API 24–35) | ARM64 / ARMv7 / x86_64 | Signierte `.apk` (`platforms/android/` — **Kotlin + Jetpack Compose Glassmorphism**, `Canvas`-Diagramme, einheitliches Icon) | Keine (keine Telemetrie & keine Google Play Services; Internet + Paketinstallation bei Updates; R8, `allowBackup=false`) | ~10 MB · Lokaler Offline-Cache |
| **iOS** | iOS 15+ (iPhone & iPad) | 64-Bit (`arm64`) | Unsignierte `.ipa` per **Sideload** (`flutter/` — **Flutter Material 3**, einheitliches Icon) | **AltStore**, **SideStore** oder **Sideloadly** (kostenlose Apple ID, Erneuerung alle 7 Tage; `ITSAppUsesNonExemptEncryption = false`) | ~20 MB · Lokaler Offline-Cache |
| **macOS** | macOS 12+ (Apple Silicon & Intel) | `arm64` (M1–M4) & `x86_64` | Ad-hoc-signierte `.dmg` (`flutter/` — **Flutter Material 3**, einheitliches Icon) | Keine (Flutter integriert; beim 1. Start unter Datenschutz & Sicherheit erlauben) | ~45 MB · Lokaler Offline-Cache |

## Installation für Alle Plattformen

> Laden Sie fertige Pakete über die [**Offizielle Website**](https://tebaldimaster.github.io/CoinCalc/#downloads) oder [**GitHub Releases**](https://github.com/TebaldiMaster/CoinCalc/releases).

### 1. Linux (`.deb` / `.flatpak` / `.tar.gz` / Quellcode)
- **Ubuntu / Zorin OS / Debian (`.deb`):** `sudo apt install ./CoinCalc-linux-0.5.3-amd64.deb`
- **Flatpak:** `CoinCalc-linux-0.5.3-x86_64.flatpak` laden und `flatpak install ./CoinCalc-linux-0.5.3-x86_64.flatpak` ausführen *(offizielle **Flathub**-Einreichung für `v0.6` geplant)*.
- **Portabel (`.tar.gz`):** `tar -xzf CoinCalc-linux-0.5.3-x86_64.tar.gz && python3 CoinCalc-linux/main.py`
- **Aus dem Quellcode:**
  1. **Abhängigkeiten installieren:**
     - Ubuntu/Debian/Zorin: `sudo apt install -y git python3 python3-gi python3-gi-cairo gir1.2-gtk-4.0 gir1.2-adw-1`
     - Fedora: `sudo dnf install -y git python3 python3-gobject python3-cairo gtk4 libadwaita`
     - Arch: `sudo pacman -S --needed git python python-gobject python-cairo gtk4 libadwaita`
  2. **Rust** von [rustup.rs](https://rustup.rs) und einen C-Compiler (`gcc`) installieren. Damit wird der gemeinsame Kern gebaut.
  3. **Klonen, Kern bauen und starten:**
     ```bash
     git clone https://github.com/TebaldiMaster/CoinCalc.git ~/.CoinCalc
     cd ~/.CoinCalc
     cargo build --release --locked --manifest-path core/Cargo.toml
     python3 main.py
     ```

### 2. Windows (`-setup.exe` / Portables `.zip`)
1. Laden Sie **`CoinCalc-Windows-0.5.3-x64-setup.exe`** oder das portable **`CoinCalc-Windows-0.5.3-x64.zip`** herunter.
2. Führen Sie den Installer ohne Adminrechte aus oder entpacken Sie die `.zip` und starten Sie `CoinCalc.exe`. Bei SmartScreen: **Weitere Informationen** → **Trotzdem ausführen**.

### 3. Android (`.apk`)
1. Laden Sie **`CoinCalc-android-0.5.3.apk`** aufs Smartphone und tippen Sie darauf.
2. Erlauben Sie bei der Erstinstallation unter **Einstellungen** unbekannte Quellen für den Browser/Dateimanager.

### 4. iOS (`CoinCalc-iOS-0.5.3.ipa` Sideload)
1. Sie benötigen einen Computer, ein Kabel, einen Apple Account (ein kostenloser genügt) und iOS 15 oder neuer. Laden Sie **`CoinCalc-iOS-0.5.3.ipa`** auf den Computer.
2. Installieren Sie Sideloadly unter Windows oder auf dem Mac. Unter Windows installieren Sie auch iTunes und iCloud von der Apple-Website, nicht aus dem Microsoft Store. Schließen Sie das iPhone oder iPad an, ziehen Sie **`CoinCalc-iOS-0.5.3.ipa`** in Sideloadly, geben Sie Ihren Apple Account ein und starten Sie.
3. Unter iOS 16 oder neuer öffnen Sie Einstellungen → Datenschutz & Sicherheit → Entwicklermodus am Ende der Liste, aktivieren ihn und starten das Gerät neu.
4. Öffnen Sie Einstellungen → Allgemein → VPN und Geräteverwaltung, tippen Sie auf Ihren Apple Account und dann auf Vertrauen. Öffnen Sie danach CoinCalc.
5. Mit einem kostenlosen Account lässt sich die App nach 7 Tagen nicht mehr öffnen, und höchstens 3 Apps können so installiert sein. Zum Erneuern wiederholen Sie Schritt 2 mit demselben Account, ohne die App zu löschen. AltStore Classic und SideStore sind Alternativen, die Apps im Hintergrund erneuern.

Offizielle Hilfe: [Sideloadly](https://sideloadly.io/) · [AltStore Classic](https://faq.altstore.io/) · [SideStore](https://docs.sidestore.io/)

### 5. macOS (`.dmg`)
1. Erfordert macOS 12 oder neuer. Laden und öffnen Sie **`CoinCalc-macOS-0.5.3.dmg`** und ziehen Sie CoinCalc in „Programme“.
2. Öffnen Sie CoinCalc. macOS zeigt eine Warnung, weil die App kein kostenpflichtiges Apple-Zertifikat hat. Schließen Sie die Warnung, ohne die App in den Papierkorb zu legen.
3. Öffnen Sie Systemeinstellungen → Datenschutz & Sicherheit, scrollen Sie zu „Sicherheit“ und klicken Sie auf „Dennoch öffnen“. Die Taste ist etwa eine Stunde lang verfügbar. Bestätigen Sie mit Ihrem Passwort. Das ist nur beim ersten Öffnen jeder Version nötig.
4. Meldet macOS, dass die App beschädigt ist, oder erscheint die Taste nicht, laden Sie die Datei erneut von der Release-Seite. Hilft das nicht, führen Sie im Terminal aus:
   ```bash
   xattr -dr com.apple.quarantine /Applications/coincalc.app
   ```

Offizielle Hilfe: [Apple](https://support.apple.com/102445)

## Tastenkürzel

| Kürzel | Aktion |
| :--- | :--- |
| `Ctrl+R` | Kurse aktualisieren |
| `Ctrl+G` | Einfach / Diagramme wechseln |
| `Ctrl+H` | Modales Hilfe-Fenster (Tastenkürzel) |
| `Ctrl + Scroll` / `Ctrl+0` | Zoom (+ / - / 100%) |
| `Ctrl+,` / `Ctrl+S` | Einstellungen öffnen |

## Feedback & Fehlerberichte

Feedback hilft, **CoinCalc** zu verbessern! [Erstellen Sie ein GitHub-Issue](https://github.com/TebaldiMaster/CoinCalc/issues/new) ([Issues ansehen](https://github.com/TebaldiMaster/CoinCalc/issues)), senden Sie direkt über **Formspree** auf [tebaldimaster.github.io/CoinCalc](https://tebaldimaster.github.io/CoinCalc/) oder nutzen Sie **Einstellungen → Hilfe → Feedback senden** / **Bericht senden** (`ERRORS_GUIDE.md`).

## Datenschutz

**CoinCalc** erfasst keine automatische Telemetrie und keine Nutzungsdaten im Hintergrund.
Die **einzigen** übermittelten Daten dienen expliziten **Feedback- oder Fehler-/Absturzberichten** (`Formspree` POST oder optional **GitHub Issue**) — nichts wird automatisch gesendet. Antwort-Adresse und Kontext sind optional, lokale Logs werden standardmäßig nach **7 Tagen** gelöscht.

## Missing Features (Plattform-Parität)

> Verfolgt in [`MISSING_FEATURES.md`](../MISSING_FEATURES.md) (OS-bedingte Update-Einschränkungen in [`WARNINGS.md`](../WARNINGS.md)):

Keine fehlenden Funktionen.

## Geplante Funktionen (Roadmap)

> Die folgenden Punkte sind **geplante Updates** (noch nicht implementiert):
- **v0.6:** Zuerst das Limit auf bis zu **10 gleichzeitige Währungen** erweitern; danach ein **3-Modi-Umschalter oben links im Diagramm** zwischen **Multi-Quellen-Modus** (auf 2 Währungen begrenzt, schließt Zusatzspalten automatisch, Farbwahl bei gleichem/verschiedenem Zeitraum), **Multi-Währungs-Modus** (gibt 2–10 Währungen bezogen auf die 1. Währung frei, anpassbare Flaggenfarben) und **Dochte- / Candlestick-Modus (OHLC)** (ebenfalls auf 2 Währungen begrenzt); automatische **50/50-Split-Ansicht mit Diagrammen** auf **iPad/Tablets** (Währungen links, Diagramm rechts, tausch- & deaktivierbar) und **aufgeklappten Foldables (Android Fold & faltbares iPhone)**; **Windows-Design-Stile** (**Windows 11**, **Windows 7 / Vista Frutiger Aero**); sowie **offizielle Flathub-Einreichung** (`com.tebaldi.CoinCalc`).
- **v0.7:** Zentrierter **Wechselkurs ↔ Ultra-Rechner**-Umschalter unterhalb der Hauptleiste (mit anfangs 3 Währungs-/Betragsfeldern samt Rechenoperatoren bis zum Gesamtergebnis sowie kleinem **„Freie Eingabe“**-Schalter für Gleichungen wie `BTC(1) + USD(20)`), plus **Interaktive Tutorials im bestehenden `?`-Hilfe-Bereich** (der aktuell Tastenkürzel enthält) für Umrechnung, Diagramme, Quellen, Rechner und Designs.
