🌐 [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | **Deutsch** | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)

# Changelog (Deutsch)

## [0.5.0] - 2026-12-16

### Hinzugefügt & Verbessert (Alle Plattformen: Linux GTK 4, Flutter & Android Kotlin)
- **Langfristige Zeiträume (`15`, `20`, `30 Jahre`) & Benutzerdefinierter Zeitraum:** Unterstützung über Yahoo Finance, Yahoo Crypto, Frankfurter (ab 1999), BCB PTAX, Bank of Canada und Binance bei Beibehaltung der Wise-Diagramme; nicht unterstützte Zeiträume bleiben abgeblendet und deaktiviert (Option B).
- **Plattformspezifische Datumsauswahl & Strikte Prüfung:** Desktop bietet maskierte Felder mit gezeichneten `/`-Schrägstrichen plus Kalender-Popover; Mobilgeräte öffnen den nativen System-Datumsdialog. Bei `Startdatum >= Enddatum` erscheint ein roter Hinweis mit dünnem Rahmen passend zum Theme.
- **Manueller/Automatischer Diagramm-Quellenwechsel:** Neue Einstellung unter **Allgemein** (Standard: **Manuell**) mit Prüfung kostenloser Quellen und blickdichtem Dropdown verfügbarer Diagramm-Anbieter.
- **Globales Datums- & Zeitformat:** Alle Zeitstempel, Tooltip-Daten, Achsen und Logs richten sich nach Sprache sowie **Datumsformat** (`Auto`, `Europäisch`, `Amerikanisch`) und **Zeitformat** (`Auto`, `24 Std.`, `12 Std. AM/PM`) unter **Darstellung**.
- **Reihenfolge unter Darstellung:** **Währungsanzeige** auf alle Plattformen an die **1. Stelle** verschoben.

## [0.4.4.1] - 2026-12-15 (Android)

### Behoben & Verbessert (Nur Android Kotlin)
- **Alle Dropdown-Menüs 100% Blickdicht:** `opaqueSurface` für `surfaceContainer*` im Glass-Design sowie explizites opakes `containerColor` (`tonalElevation = 0.dp`) für alle 9 Android-`DropdownMenu`-Popups (Diagrammzeitraum, Quellenwahl und Einstellungen) gesetzt, während Karten ihren Glaseffekt behalten.
- **Abgerundete „Über“-Schaltflächen im Zorin-/Libadwaita-Stil:** Die Zeilen im Android-Dialog **Über** (*Offizielle Website*, *GitHub*, *Flathub*, *Weitere Plattformen*) erscheinen nun als eng gruppierte, leichtere abgerundete Boxen (`16.dp` außen / `6.dp` innen) mit sauberem Kontrast zum Hintergrund. *(Linux & iOS bleiben auf `0.4.4`; Windows & macOS auf `0.4.3.2`.)*

## [0.4.4] - 2026-12-15

### Hinzugefügt & Behoben (Linux GTK 4, Android Kotlin & iOS)
- **Adaptiver Auto-Kontrast (Linux GTK 4 & Android):** Neue Option **Automatischen Kontrast beibehalten** unter **Darstellung** (standardmäßig aktiv) passt Text, Rahmen und Karten bei benutzerdefinierter Hintergrundfarbe automatisch an.
- **Markdown-Changelog, nicht vorausgewählte Lizenz & neutrales Über-Menü (Linux GTK 4):** Das Changelog rendert Markdown-Überschriften, Listen, Fett-/Code-Formatierung und Links übersichtlich; die Lizenz markiert beim Öffnen keinen Text mehr vor und **Weitere Plattformen** behält dieselbe neutrale Hintergrundpalette wie die übrigen Punkte.
- **Absturzfreies „Über“-Popup (Android) & Pfeil ↑ beim Einklappen (Android & iOS):** „Über“ öffnet unter Android wieder als stabiles `AlertDialog`-Popup (`R.drawable.ic_launcher_fg`); der Pfeil zum Einklappen des Rechners zeigt auf Android und iOS nun nach oben (`↑`) *(Windows und macOS bleiben unverändert auf `v0.4.3.2`)*.

## [0.4.3.2] - 2026-12-15

### Behoben & Verbessert (Alle Plattformen)
- **Klarere Übersetzung für Quellenwechsel (PT-BR & ES in GTK 4, Flutter & Android):** Portugiesisch und Spanisch präzisiert (Französisch unverändert), um Verwechslungen mit der Schriftfarbe zu vermeiden.
- **Dynamische Text-/Symbolfarben & 100% deckende Einstellungen:** `LocalContentColor` unter Android korrigiert, damit Tausch-Pfeil (`⇄`), *"Mit Gebühr (Wise)"* und App-Leisten-Symbole der Schrift-/Akzentfarbe folgen (sowie `iconTheme`/`onSurface` in Flutter); Einstellungen unter Android sind nun vollständig blickdicht.
- **Sofortige Neuberechnung beim Währungstausch (`⇄`):** `getPairRate()` und Swap-Logik unter Android/Flutter korrigiert (oberer Betrag bleibt fix, unterer Betrag und Wise-Gebühr werden sofort neu berechnet; GTK 4 aktualisiert zudem das Diagramm).
- **Einklappbarer Rechner & Hintergrund-Tipp (Android & Flutter):** Neue Schaltfläche **Einklappen** unter dem Tastenfeld sowie Schließen durch Tippen auf den Hintergrund.
- **Eigene „Über“-Seite mit Zurück-Pfeil (Android & Flutter):** Kompaktes Popup durch eine integrierte App-Seite mit Zurück-Navigation (`←`) ersetzt.
- **Robuste Update-Prüfung & Aktuell-Hinweis:** Web-Redirect-Fallback gegen API-Ratenlimits ergänzt sowie deutlicher Hinweis mit aktueller Versionsnummer bei bereits aktuellem Stand.

## [0.4.3.1] - 2026-12-15

### Hinzugefügt & Verbessert
- **Offizielle Website & Einklappbares Menü „Weitere Plattformen“ unter Über (GTK 4, Flutter & Android Kotlin):** Link zur **Offiziellen Website** oberhalb von GitHub ergänzt und `Mobile` durch ein dynamisches Untermenü ersetzt, das nur die jeweils anderen Plattformen (`Linux`, `Android`, `iOS`, `macOS`, `Windows`) verlinkt.
- **Dynamischer Abstand & Größenanpassung unter GTK 4:** Größerer unterer Rand und automatisches Auf-/Zuklappen der Fensterhöhe beim Öffnen/Schließen von **Weitere Plattformen**.

## [0.4.3] - 2026-12-15

### Hinzugefügt
- **Einheitliches App-Icon auf allen Plattformen:** Das Desktop-Icon ([`assets/coincalc.svg`](../assets/coincalc.svg)) wird nun für **Android Kotlin**, **Flutter** (iOS, macOS, Windows) und **Windows GTK 4** verwendet.
- **Android Kotlin Parität & Glassmorphism-Design:** Neues Standard-Theme **Glass** (inspiriert von Semifusa Android Player), geteilte Einstellungen (**Allgemein**, **Erscheinungsbild**, **Hilfe**), **Erweiterter Modus mit interaktivem `Canvas`-Diagramm**, 28 Fiat-Währungen, 13 Kryptowährungen, Suche, Offline-Cache und alle Quellen.
- **Mobile Eingabe & Sichtbare Rahmen:** Neue Mobil-Option unter **Erscheinungsbild** (**Interner Rechner (Standard)** unterdrückt die Systemtastatur direkt unter dem aktiven Feld vs **Zifferntastatur mit Symbolen**); Währungsbuttons mit klarem Rahmen.
- **`Kürzel — Name`, Hintergrundfarbe & Update-Dialog:** Neues Standardformat **Kürzel — Name**, benutzerdefinierte **Hintergrundfarbe**, Start-Update-Popup, 1-Satz-Änderungszusammenfassung in den Einstellungen, Auto-Update-Fehlerdialog, geführte Android-APK-Berechtigung und iOS-Update-Anleitung.

### Geändert & Sicherheit
- **Nur-Fiat-`+`-Button:** Fügt niemals automatisch Kryptowährungen hinzu und ersetzt nicht berechenbare Fiat-Währungen.
- **OWASP-Härtung & CI:** Private `0o600`-Logs, strikte `#RRGGBB`-Validierung, AST-Limits, HTTPS- und 2-MB-Schutz, CRLF-Bereinigung, Android R8/`allowBackup=false`/`usesCleartextTraffic=false`, vollständige Flutter-Verläufe und Release-Upload-Retries.

## [0.4.2] - 2026-12-14

### Behoben
- **Krypto-Verlaufsdiagramme (CoinGecko, Binance, Kraken, Yahoo Crypto):** Fiat → Krypto-Paare per automatischer Invertierung korrigiert, **Kraken**-OHLC-Verlauf implementiert, Nicht-USD-Paare bei **Yahoo Crypto** korrigiert und automatischer Verlaufs-Fallback ergänzt.
- **Konsistente Zeitraum-Verfügbarkeit & Auto-Rückkehr zu Einfach (`chart.py`, `window.py`, Flutter):** Das Zeitraum-Menü zeigt verfügbare/ausgegraute Zeiträume konsistent passend zur gewählten Quelle an; ein Wechsel Krypto → Fiat mit doppeltem Paar (`USD/USD`) im erweiterten Modus klappt automatisch auf Einfach zurück.
- **Getrennte Fehlerdialoge (`CC-HIST-002`), Fenster/Speicher, Wise & `1h`/`24h`-Zeiträume:** GTK-4-Layout-Schleife beim Wechsel von Erweitert zu Einfach mit Krypto behoben; **Wise**-Fallback bei kleinen Beträgen korrigiert und Gebühren-/Steueranzeige unter dem Wert wiederhergestellt (**Abzugsbetrag + Prozentsatz**); **Stunde (1h)** ergänzt, **Tag (24h)** auf echte letzte 24 Stunden korrigiert und Xvfb-Screenshot-Prüfung (`coincalc-verify` + interne Checkliste) hinzugefügt.

## [0.4.1] - 2026-12-14

### Hinzugefügt
- **Native Android-App (Kotlin + Jetpack Compose / Material You) (`android_kotlin/`):** Material 3 mit dynamischen Farben, gruppierter Quellen-Pille, 2–4 Währungen, Untereinheiten-Skalen, Rechner und Fehlerbericht.
- **Automatischer Quellenwechsel (`auto_fallback_source`):** Standardmäßig aktiv; wechselt automatisch zu einer kompatiblen Quelle (abschaltbar unter **Allgemein**).
- **Changelog-Ansicht & Einheitliches Hilfe-Menü (`Einstellungen → Hilfe`):** **Changelog** in allen 6 Sprachen, klickbares **Über**-Menü mit eigenem Dialog und alle Hilfe-Optionen gemeinsam gruppiert (Linux GTK 4, Flutter und Android Kotlin).
- **Getrennte Update-Optionen:** **Automatisch nach Updates suchen** getrennt von **Automatisch aktualisieren** (deaktiviert, wenn die automatische Suche aus ist).
- **Intuitive Quellen-Pille:** `[Fiat | Krypto]`-Schalter zusammen mit dem aktiven Quellen-Dropdown.

### Behoben
- **Währungswechsel (Fiat ↔ Krypto):** Bereinigt alte Skalen, synchronisiert die Ansicht, berechnet sofort neu und zeigt bei Fehlern ein Dialogfeld (`CC-SRC-003` / `CC-NET-001`).

## [0.4.0] - 2026-12-14

### Hinzugefügt
- **13 Kryptowährungen & Stablecoins:** `BTC`, `ETH`, `SOL`, `BNB`, `XRP`, `ADA`, `LTC`, `LINK`, `USDT`, `USDC`, `DAI`, `EURC` + **Pearl (`PEARL`)**, mit **CoinGecko**, **Binance**, **Kraken** und **Yahoo Finance (Crypto)** gleichzeitig mit Fiat-Quellen.
- **Untereinheiten-Skalen:** `BTC / mBTC / sat`, `ETH / mETH / Gwei`, `SOL / mSOL / lamport`, `LTC / mLTC / litoshi`.
- **Zoom & Dynamische Skalierung:** `Ctrl + Scroll`, `Ctrl+0`, Prozentwert unter **Erscheinungsbild**, automatische Fensterskalierung und ~4–5 pt größeres Rechenergebnis.

## [0.3.1] - 2026-12-14

### Hinzugefügt
- **Banco Central do Brasil (PTAX)** und **Bank of Canada**; dezenter GitHub-Link auf **Tebaldi** und Link-Bereich (*demnächst*).

### Behoben
- **Wise "Mit Gebühr/Steuer":** Hält den 1. Block immer als feste Referenz.

## [0.3.0] - 2026-12-14

### Hinzugefügt
- **Flutter-Multiplattform-App (`flutter_app/`):** Material 3 für **Android**, **iOS** und **Windows** (2–4 Währungen, 6 Quellen, Rechner, `fl_chart`-Diagramme, 6 Sprachen, Fehlerberichte).
- **MIT-Lizenz, Datenschutz & Dokumentation:** `LICENSE`-Anzeige unter **Hilfe → Lizenz** in allen Versionen, mehrsprachige READMEs/Changelogs in `docs/` und Datenschutzhinweis.
- **GitHub Actions:** Workflows `build-windows.yml` und `build-flutter.yml` (Android APK, Windows, iOS).

## [0.2.0] - 2026-12-14

### Hinzugefügt
- **Fehlerbericht & Diagnose:** Strukturierte Fehlercodes (`CC-NET-001` usw.), Schaltfläche **Fehler melden** mit optionalem Antwort-E-Mail-Feld und automatischem `mailto:36236888+TebaldiMaster@users.noreply.github.com`-Bericht inkl. Sitzungsprotokoll.
- **Sitzungs- & Dauerprotokoll:** Temporäres Protokoll (`/tmp/coincalc-session.log`) sowie Option **Protokolle nach Beenden speichern** (`persist_logs`, standardmäßig aus) unter **Einstellungen → Allgemein**.
- **Feedback & Updates unter Hilfe:** Formular **Feedback senden**, Schaltfläche **Nach Updates suchen** (`updater.py` für GitHub/APT/Flathub) und Option **Automatisch aktualisieren** unter **Allgemein**.
- **Übersetzungen & Tests:** Vollständige Übersetzungen in 6 Sprachen und Unit-Tests.

## [0.1.0] - 2026-12-14

### Hinzugefügt
- Native **GTK 4 + Libadwaita** Oberfläche, Offline-Cache, 2–4 Währungen (`+`, `×`, `⇄`), bidirektionale Eingabe und Währungssuche.
- Quellen: **Wise** (inkl. **Mit Gebühr/Steuer**), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (EZB)**, **Banco Central (PTAX)** und **Open ExchangeRate-API**.
- Rechner mit Tastenfeld (`Ctrl+T`), Einfach/Erweitert (`Ctrl+M`) mit **Cairo**-Diagrammen, 2–10 Nachkommastellen, Themen/Akzent-/Schriftfarben, 6 Sprachen und `.desktop`-Starter.
