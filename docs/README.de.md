<div align="center">

🌐 [English](../README.md) | [Português (Brasil)](README.pt-BR.md) | [Español](README.es.md) | **Deutsch** | [Français](README.fr.md) | [日本語](README.ja.md)

<sub>Changelog: [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)</sub>

# CoinCalc

**Nativer GTK 4 & Libadwaita Währungsrechner und Wechselkurs-Tracker für Linux.**

[![Version](https://img.shields.io/badge/Version-0.5.1-blue.svg)](CHANGELOG.de.md)
[![Lizenz: MIT](https://img.shields.io/badge/Lizenz-MIT-green.svg)](../LICENSE)
[![Python](https://img.shields.io/badge/Python-3.10%2B-3776AB.svg)](https://www.python.org/)
[![GTK4](https://img.shields.io/badge/GTK-4-4A86CF.svg)](https://gtk.org/)
[![Libadwaita](https://img.shields.io/badge/Libadwaita-1.5%2B-3584E4.svg)](https://gnome.pages.gitlab.gnome.org/libadwaita/)

</div>

---

## Zweck

**CoinCalc** integriert sich nahtlos in Zorin OS und GNOME und bietet schnelle Währungsumrechnungen sowie historische Kursanalysen — inklusive **Wise**-Gebührensimulation, Offline-Cache und umfangreicher Anpassung.

## Funktionen

- **Mehrwährungsrechner (2 bis 4 Spalten):** Bis zu 4 Währungen gleichzeitig (`+` / `×`), bidirektionale Bearbeitung, benachbartes Tauschen (`⇄`) und Speicherung der zuletzt genutzten Währungen.
- **Simultane Kursquellen (Fiat + Krypto):** **Wise** (inkl. Gebühr/Steuer), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (EZB)**, **Banco Central do Brasil (PTAX)**, **Bank of Canada**, **Open ExchangeRate-API** + **CoinGecko**, **Binance**, **Kraken** und **Yahoo Finance (Crypto)** für 12 Kryptos/Stablecoins + **Pearl (`PEARL`)**, mit Untereinheiten-Skalen (`sat`, `Gwei`, `lamport`, `litoshi`) und automatischem Quellenwechsel.
- **Zoom & Dynamische Skalierung:** `Ctrl + Scroll`, `Ctrl+0`, Prozentwert unter Erscheinungsbild und automatische Fensterskalierung.
- **Integrierter Rechner:** Mathematische Ausdrücke (`150 + 45`, `200 * 1.15`, `%`), Rechnersymbol direkt im fokussierten Desktop-Feld (**Manuell** / **Automatisch**) und **`Einklappen ↑`**-Schaltfläche (`Ctrl+T`).
- **Einfach- & Diagramme-Modus (`Ctrl+G`) & Hilfe (`?` / `Ctrl+H`):** Interaktive **Cairo**-Verlaufsdiagramme (**1h**, **24h**, **Woche**, **15 Tage**, **Monat**, **Quartal**, **Halbjahr**, **Jahr** [Standard], **Jahrzehnt**, **15J**, **20J**, **30J** [1996–2026 über BCB PTAX], **Benutzerdefiniert** mit Desktop-Kalender / nativem Mobile-Dialog & `Start < Ende`-Prüfung), **Manueller/Automatischer Diagramm-Quellenwechsel + smarte Quellenliste**, Min, Max, Änderung (`%`) und Hover-Tooltip.
- **Einstellungen (`Ctrl+,` / `Ctrl+S`):** 2–10 Nachkommastellen, **Glass**-Standarddesign (Android)/System/Hell/Dunkel, Akzent-, Schrift- & Hintergrundfarbe, **Automatischer Kontrast (`WCAG >= 4.2:1`)**, sprachabhängiges **Datums- & Zeitformat**, Standardanzeige **`Kürzel — Name`**, mobile Eingabe (**interner Rechner vs. Zifferntastatur**), gegliederte Reiter **Allgemein** & **Erscheinungsbild**, **Über** mit Website & **Weitere Plattformen**, 6-sprachiger Changelog & geführte Updates.
- **Diagnose & Feedback:** Fehlercodes (`CC-NET-001`), optionales Sitzungsprotokoll und 1-Klick-E-Mail-Bericht.

## Technologien

- **Python 3, GTK 4 & Libadwaita (`PyGObject`), Cairo (`pycairo`), CSS & SVG:** Native Linux-Version sowie Windows GTK 4 (`PyInstaller`).
- **Dart & Flutter (`flutter_app/`):** Plattformübergreifende **Material You (Material 3)**-Builds für **Windows**, **iOS** und **macOS** (`fl_chart`, `http`, `shared_preferences`, `url_launcher`).
- **Kotlin & Jetpack Compose (`android_kotlin/`):** Native Android-App mit **Glassmorphism**-Design, `Canvas`-Diagrammen, `FileProvider` und R8/ProGuard (`Gradle`).
- **HTML5, CSS3 & JavaScript (`site/`):** Offizielle Website auf GitHub Pages.
- **Paketierung & CI/CD:** `.deb`, `.flatpak`, **Inno Setup** (`.exe`), `.ipa`, `.dmg`, SVG/PNG/ICO und **GitHub Actions**.

## Kompatibilität & Systemanforderungen

| Plattform | Betriebssystem & Version | Architektur | Paketformate, Code & UI | Abhängigkeiten & Sicherheit | Speicherplatz & Offline-Modus |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Linux** | Zorin OS 18+, Ubuntu, Debian, Fedora, Arch (X11 / Wayland) | `x86_64` / `arm64` | `.deb`, `.flatpak`, portables `.tar.gz`, Quellcode (`coincalc/` — **GTK 4 + Libadwaita**, Cairo, einheitliches Icon) | `.flatpak`: GNOME Platform 47 Runtime enthalten; `.deb`/Quellcode: Python 3.10+, GTK 4, Libadwaita 1.5+, PyGObject, `pycairo` · OWASP (`0o600`, AST/`#RRGGBB`) | ~25 MB · Voller Offline-Cache (`rates_cache.json`) |
| **Windows** | Windows 10 / 11 (64-Bit) | `x86_64` | Installer (`-setup.exe`) & Portabel (`.zip`) als **Zorin OS (GTK 4)** oder **Material You (Flutter `flutter_app/`)**, einheitliches Icon | Keine (GTK 4/Cairo oder Flutter integriert; Benutzerinstallation ohne Admin; OWASP HTTPS) | ~30 MB (Flutter) bis ~65 MB (GTK 4) · Offline-Cache |
| **Android** | Android 7.0 Nougat – Android 15 (API 24–35) | ARM64 / ARMv7 / x86_64 | Signierte `.apk` (`android_kotlin/` — **Kotlin + Jetpack Compose Glassmorphism**, `Canvas`-Diagramme, einheitliches Icon) | Keine (keine Telemetrie & keine Google Play Services; Internet + Paketinstallation bei Updates; R8, `allowBackup=false`) | ~10 MB · Lokaler Offline-Cache |
| **iOS** | iOS 12+ (iPhone & iPad) | 64-Bit (`arm64`) | Unsignierte `.ipa` per **Sideload** (`flutter_app/` — **Flutter Material 3**, einheitliches Icon) | **AltStore**, **SideStore** oder **Sideloadly** (kostenlose Apple ID, Erneuerung alle 7 Tage; `ITSAppUsesNonExemptEncryption = false`) | ~20 MB · Lokaler Offline-Cache |
| **macOS** | macOS (Apple Silicon & Intel) | `arm64` (M1–M4) & `x86_64` | Ad-hoc-signierte `.dmg` (`flutter_app/` — **Flutter Material 3**, einheitliches Icon) | Keine (Flutter integriert; Gatekeeper beim 1. Start freigeben) | ~45 MB · Lokaler Offline-Cache |

## Installation für Alle Plattformen

> Laden Sie fertige Pakete über die [**Offizielle Website**](https://tebaldimaster.github.io/CoinCalc/#downloads) oder [**GitHub Releases**](https://github.com/TebaldiMaster/CoinCalc/releases).

### 1. Linux (`.deb` / `.flatpak` / `.tar.gz` / Quellcode)
- **Ubuntu / Zorin OS / Debian (`.deb`):** `sudo apt install ./CoinCalc-linux-all.deb`
- **Flatpak:** `CoinCalc-linux-x86_64.flatpak` laden und `flatpak install ./CoinCalc-linux-x86_64.flatpak` ausführen *(offizielle **Flathub**-Einreichung für `v0.6` geplant)*.
- **Portabel (`.tar.gz`):** `tar -xzf CoinCalc-linux-x86_64.tar.gz && python3 CoinCalc-linux/main.py`
- **Aus dem Quellcode:**
  1. **Abhängigkeiten installieren:**
     - Ubuntu/Debian/Zorin: `sudo apt install -y git python3 python3-gi python3-cairo gir1.2-gtk-4.0 gir1.2-adw-1`
     - Fedora: `sudo dnf install -y git python3 python3-gobject python3-cairo gtk4 libadwaita`
     - Arch: `sudo pacman -S --needed git python python-gobject python-cairo gtk4 libadwaita`
  2. **Klonen & Starten:**
     ```bash
     git clone https://github.com/TebaldiMaster/CoinCalc.git ~/.CoinCalc
     cd ~/.CoinCalc && python3 main.py
     ```

### 2. Windows (`-setup.exe` / Portables `.zip`)
1. Laden Sie **`CoinCalc-windows-x86_64-setup.exe`** (Zorin GTK 4) oder **`CoinCalc-flutter-windows-setup.exe`** (Material You Flutter) bzw. das passende `.zip` herunter.
2. Führen Sie den Installer ohne Adminrechte aus oder entpacken Sie die `.zip` und starten Sie `CoinCalc.exe`. Bei SmartScreen: **Weitere Informationen** → **Trotzdem ausführen**.

### 3. Android (`.apk`)
1. Laden Sie **`CoinCalc-android-kotlin.apk`** aufs Smartphone und tippen Sie darauf.
2. Erlauben Sie bei der Erstinstallation unter **Einstellungen** unbekannte Quellen für den Browser/Dateimanager.

### 4. iOS (`CoinCalc-iOS-unsigned.ipa` Sideload)
1. Laden Sie **`CoinCalc-iOS-unsigned.ipa`** und installieren Sie sie via **AltStore**, **SideStore** oder **Sideloadly** mit Ihrer Apple ID.
2. Vertrauen Sie dem Profil unter **Einstellungen → Allgemein → VPN & Geräteverwaltung** (bei kostenloser Apple ID alle 7 Tage erneuern).

### 5. macOS (`.dmg`)
1. Öffnen Sie **`CoinCalc-macOS.dmg`** und ziehen Sie **CoinCalc** in **Programme**.
2. Falls Gatekeeper blockiert: Rechtsklick → **Öffnen** oder im Terminal `xattr -cr /Applications/coincalc.app`.

## Tastenkürzel

| Kürzel | Aktion |
| :--- | :--- |
| `Ctrl+R` | Kurse aktualisieren |
| `Ctrl+G` | Einfach / Diagramme wechseln |
| `Ctrl+H` | Hilfe / Tastenkürzel ein-/ausblenden |
| `Ctrl+T` | Rechner ein-/ausblenden |
| `Ctrl + Scroll` / `Ctrl+0` | Zoom (+ / - / 100%) |
| `Ctrl+,` / `Ctrl+S` | Einstellungen öffnen |

## Feedback & Fehlerberichte

Feedback hilft, **CoinCalc** zu verbessern! [Erstellen Sie ein GitHub-Issue](https://github.com/TebaldiMaster/CoinCalc/issues/new) ([Issues ansehen](https://github.com/TebaldiMaster/CoinCalc/issues)), nutzen Sie den Feedback-Bereich auf [tebaldimaster.github.io/CoinCalc](https://tebaldimaster.github.io/CoinCalc/) oder in der App **Einstellungen → Hilfe → Feedback senden** / **Fehler melden**.

## Datenschutz

**CoinCalc** erfasst keine automatische Telemetrie und keine Nutzungsdaten im Hintergrund.
Die **einzigen** erfassten Daten dienen ausschließlich **Fehler-/Absturzberichten sowie Feedback**, und **auch das ist völlig optional** — es wird nichts automatisch gesendet. Ein E-Mail-Entwurf (`mailto:`) wird nur geöffnet, wenn Sie ausdrücklich auf **Fehler melden** oder **Feedback senden** klicken (eine Antwort-E-Mail-Adresse ist ebenfalls optional).

## Missing Features (Plattform-Parität)

> Verfolgt in [`MISSING_FEATURES.md`](../MISSING_FEATURES.md) — aktuelle Einschränkungen außerhalb von Desktop-Linux (GTK 4):
- **Natives Android (`android_kotlin/`):**
  - Stille Selbstaktualisierung ohne System-Installationsdialog ist außerhalb von Google Play durch Android eingeschränkt (CoinCalc führt zur Berechtigung und startet den `.apk`-Installer direkt).
  - Freies RGBA-Farbrad (`ColorWheel`): nutzt kuratierte Kontrast-Paletten.
  - Physische Tastenkürzel (`Ctrl+R`, `Ctrl+G`, `Ctrl+H`, `Ctrl+T`, `Ctrl+0`, `Ctrl+Scroll`): mobil durch App-Leiste und Zoom-Regler ersetzt.
- **Flutter (`flutter_app/` — iOS, macOS, Windows):**
  - **iOS:** Apples Sandbox verbietet direkte `.ipa`-Installation; CoinCalc zeigt ein Schritt-für-Schritt-Tutorial (`SideStore`/`AltStore`/`Sideloadly`).
  - **macOS / Portables Windows:** Öffnet die GitHub-Release-Seite für `.dmg` bzw. `.exe`/`.zip`.
  - Freies RGBA-Farbrad sowie GTK-spezifische Gesten.
- **Natives Linux (`coincalc/` — GTK 4):** Keine fehlenden Funktionen (`flatpak update` direkt bei Flatpak).

## Geplante Funktionen (Roadmap)

> Die folgenden Punkte sind **geplante Updates** (noch nicht implementiert):
- **v0.6:** Zuerst das Limit auf bis zu **10 gleichzeitige Währungen** erweitern; danach ein **3-Modi-Umschalter oben links im Diagramm** zwischen **Multi-Quellen-Modus** (auf 2 Währungen begrenzt, schließt Zusatzspalten automatisch, Farbwahl bei gleichem/verschiedenem Zeitraum), **Multi-Währungs-Modus** (gibt 2–10 Währungen bezogen auf die 1. Währung frei, anpassbare Flaggenfarben) und **Dochte- / Candlestick-Modus (OHLC)** (ebenfalls auf 2 Währungen begrenzt); automatische **50/50-Split-Ansicht mit Diagrammen** auf **iPad/Tablets** (Währungen links, Diagramm rechts, tausch- & deaktivierbar) und **aufgeklappten Foldables (Android Fold & faltbares iPhone)**; **Windows-Design-Stile** (**Windows 11**, **Windows 7 / Vista Frutiger Aero**); sowie **offizielle Flathub-Einreichung** (`com.tebaldi.CoinCalc`).
- **v0.7:** Zentrierter **Wechselkurs ↔ Ultra-Rechner**-Umschalter unterhalb der Hauptleiste (mit anfangs 3 Währungs-/Betragsfeldern samt Rechenoperatoren bis zum Gesamtergebnis sowie kleinem **„Freie Eingabe“**-Schalter für Gleichungen wie `BTC(1) + USD(20)`), plus **Interaktive Tutorials im bestehenden `?`-Hilfe-Bereich** (der aktuell Tastenkürzel enthält) für Umrechnung, Diagramme, Quellen, Rechner und Designs.
