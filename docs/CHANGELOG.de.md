🌐 [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | **Deutsch** | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)

# Changelog (Deutsch)

Alle wesentlichen Änderungen an **CoinCalc** werden in dieser Datei dokumentiert.

Das Format basiert auf [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
und dieses Projekt folgt [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.5.1] - 2026-12-16

### Behoben & Hinzugefügt (Alle Plattformen: Linux GTK 4, Flutter & Android Kotlin)
- **Echte Korrektur für 30 Jahre (`30y`):** Verlaufsabfragen von **BCB PTAX** werden in maximal `10`-Jahres-Fenstern mit `$select=cotacaoVenda,dataHoraCotacao` unter `2 MB` gehalten und liefern echte **30 Jahre (1996–2026)**; nicht unterstützte `30y`-Einträge bei **Yahoo Finance** und **Yahoo Crypto** (Daten erst ab Nov. 2003) wurden entfernt, sodass `30 Jahre` unter Option B sauber abgeblendet/deaktiviert wird.
- **Neue Zeiträume (`15d`, `3m`, `6m`) & Startstandard `Jahr`:** **15 Tage**, **Quartal (`3m`)** und **Halbjahr (`6m`)** in allen unterstützten Quellen und 6 Sprachen hinzugefügt (`1h → 24h → Woche → 15 Tage → Monat → Quartal → Halbjahr → Jahr → Jahrzehnt → 15J → 20J → 30J → Benutzerdefiniert`); Erststart-Standard von `Woche` auf **`Jahr` (`year`)** umgestellt.
- **Einheitliches Diagrammsymbol (`Ctrl+G`) & Einklappbare Hilfe (`?` / `Ctrl+H`):** Textschalter *„Einfach / Erweitert“* durch das **Diagrammsymbol** mit Tooltip *„Diagramme anzeigen“* (`Ctrl+G` auf Desktop; Modus in allen 6 Sprachen zu **Diagramme** umbenannt) ersetzt; **`?`-Hilfe-Button** zwischen Diagramme und Einstellungen (`„Hilfe“`-Tooltip, `Ctrl+H` auf Desktop) öffnet darunter ein einklappbares **Tastenkürzel**-Feld. *(Interaktive Tutorials folgen in `v0.8.0`.)*
- **Einheitliches Rechner-Verhalten & Desktop-Feldsymbol:** Option *„Rechner-Verhalten“* unter **Einstellungen → Allgemein → App-Verhalten** vereinheitlicht; auf Desktop (GTK 4 & Flutter) Kopfleisten-Symbol entfernt, Rechnersymbol **im** fokussierten Eingabefeld platziert (`Manuell` Standard öffnet bei Klick/`Ctrl+T`; `Automatisch` öffnet bei Fokus und klappt außerhalb ein) sowie **`Einklappen ↑`**-Button darunter ergänzt.
- **Neu Gegliederte Einstellungen & Klare Beschriftungen:** **Allgemein** in **App-Verhalten**, **Quellen und Diagramme** und **Updates und Diagnose** unterteilt; **Erscheinungsbild** in **Anzeigeverhalten** (*Sprache → Datumsformat → Zeitformat → Standard-Anzeigemodus → Währungsanzeige → Dezimalstellen → Zoom %*) und **Farben und Designs** gegliedert (doppelte Bezeichnung *„Benutzerdefinierte Farbe“* in **Benutzerdefinierte Akzentfarbe** und **Benutzerdefinierte Schriftfarbe** getrennt).
- **Linux-Changelog-Standard in 6 Sprachen:** Englisches `CHANGELOG.md` als 1:1-Strukturvorlage etabliert (`coincalc-linux-changelog-standard`), Web-Leiste (`🌐 [...]`) und rohe relative Links im Linux-GTK-4-Viewer (und Flutter) entfernt, alle 5 übersetzten Changelogs strukturell angeglichen und das In-App-Changelog unter Android Kotlin 6-sprachig lokalisiert.

## [0.5.0] - 2026-12-16

### Hinzugefügt & Verbessert (Alle Plattformen: Linux GTK 4, Flutter & Android Kotlin)
- **Langfristige Zeiträume (`15y`, `20y`, `30y`) & Benutzerdefinierter Zeitraum:** **15 Jahre**, **20 Jahre**, **30 Jahre** und **Benutzerdefiniert** über Yahoo Finance, Yahoo Crypto, Frankfurter (seit 1999), BCB PTAX (`$top=15000`), Bank of Canada und Binance bei Beibehaltung der Wise-Diagramme; nicht unterstützte Zeiträume bleiben abgeblendet und deaktiviert (Option B).
- **Plattformspezifische Datumsauswahl & Strikte Prüfung:** Desktop bietet maskierte Felder mit gezeichneten `/` (`TT/MM/JJJJ` / `MM/TT/JJJJ`) plus Kalender-Popover; Mobilgeräte öffnen native System-Datumsdialoge. Bei `Startdatum >= Enddatum` erscheint ein roter Hinweis mit dünnem Rahmen passend zum Theme.
- **Manueller/Automatischer Diagramm-Quellenwechsel & Smartes Menü:** Option **Automatischer Diagramm-Quellenwechsel** in **Allgemein** (Standard: **Manuell**); im manuellen Modus werden kostenlose Quellen geprüft und in einem blickdichten Dropdown angeboten (Wise-Konvertierung bleibt erhalten).
- **Globales Datums- & Zeitformat:** Zeitstempel, X-Achse/Tooltips, Picker und Protokolle richten sich nach Sprache sowie **Erscheinungsbild** (**Datumsformat**: `Auto`, `Europäisch`, `Amerikanisch`; **Zeitformat**: `Auto`, `24 Std.`, `12 Std. AM/PM`).
- **Reihenfolge unter Erscheinungsbild:** **Währungsanzeige** auf allen Plattformen an die **1. Stelle** verschoben.

## [0.4.4.1] - 2026-12-15 (Android)

### Behoben & Verbessert (Nur Android Kotlin)
- **Alle Dropdown-Menüs 100% Blickdicht:** `opaqueSurface` für `surfaceContainer*` im Glass-Theme sowie explizites opakes `containerColor` (`tonalElevation = 0.dp`) für alle 9 Android-`DropdownMenu`-Popups gesetzt, während Karten ihren Glaseffekt behalten.
- **Abgerundete „Über“-Schaltflächen im Zorin-/Libadwaita-Stil:** Zeilen im Dialog **Über** (*Offizielle Website*, *GitHub*, *Flathub*, *Weitere Plattformen*) als gruppierte, abgerundete Boxen (`16.dp` außen / `6.dp` innen) mit sauberem Kontrast gestaltet. *(Linux & iOS bleiben auf `0.4.4`; Windows & macOS auf `0.4.3.2`.)*

## [0.4.4] - 2026-12-15

### Hinzugefügt & Behoben (Linux GTK 4, Android Kotlin & iOS)
- **Adaptiver Auto-Kontrast (Linux GTK 4 & Android):** Option **Automatischen Kontrast beibehalten** unter **Erscheinungsbild** (standardmäßig aktiv) passt Text, Rahmen und Karten (`WCAG >= 4.2:1`) bei eigenem Hintergrund automatisch an.
- **Markdown-Changelog, nicht vorausgewählte Lizenz & neutrales Über-Menü (Linux GTK 4):** Rendert Überschriften, Listen, Fett-/Code-Formatierung und Links per Pango; Lizenz ohne automatische Textauswahl; neutrales Farbverhalten unter **Weitere Plattformen**.
- **Absturzfreies „Über“-Popup (Android) & Pfeil ↑ beim Einklappen (Android & iOS):** `AlertDialog` unter Android über PNG `R.drawable.ic_launcher_fg` wiederhergestellt; Einklapp-Pfeil zeigt auf Android und iOS nach oben (`↑`).

## [0.4.3.2] - 2026-12-15

### Behoben & Verbessert (Alle Plattformen)
- **Klarere Übersetzung für Quellenwechsel (PT-BR & ES in GTK 4, Flutter & Android):** Portugiesisch und Spanisch präzisiert, um Verwechslungen mit Schriftfarben auszuschließen (Französisch unverändert).
- **Dynamische Text-/Symbolfarben & 100% deckende Einstellungen:** `LocalContentColor` unter Android sowie `iconTheme`/`onSurface` in Flutter korrigiert; Einstellungen unter Android vollständig blickdicht.
- **Sofortige Neuberechnung beim Tauschen (`⇄`) & Chart-Sync:** `getPairRate()` und Swap unter Android/Flutter sowie Chart-Aktualisierung unter GTK 4 korrigiert.
- **Einklappbarer Rechner & Hintergrund-Tipp (Android & Flutter):** Button **Einklappen** und Schließen beim Antippen des Hintergrunds ergänzt.
- **Eigene „Über“-Seite mit Zurück-Pfeil (Android & Flutter) & Update-Prüfung mit Web-Redirect-Fallback.**

## [0.4.3.1] - 2026-12-15

### Hinzugefügt & Verbessert
- **Offizielle Website & Einklappbares Menü „Weitere Plattformen“ unter Über (GTK 4, Flutter & Android Kotlin):** Link zur **Offiziellen Website** oberhalb von GitHub und dynamisches Untermenü für alle jeweils anderen Plattformen.
- **Dynamischer Abstand & Größenanpassung unter GTK 4** beim Ein-/Ausklappen.

## [0.4.3] - 2026-12-15

### Hinzugefügt
- **Einheitliches App-Icon auf allen Plattformen:** [`assets/coincalc.svg`](../assets/coincalc.svg) für Android Kotlin, Flutter und Windows GTK 4.
- **Android-Kotlin-Parität & Glassmorphism-Design:** Glass-Theme, Tabs, interaktive `Canvas`-Diagramme, Suche, 28 Fiat- & 13 Krypto-Währungen und alle Anbieter.
- **Mobile Eingabe & Sichtbare Rahmen:** Wahl zwischen **Internem Rechner (Standard)** und **Zifferntastatur**; sichtbare Rahmen um Währungsschaltflächen.
- **Anzeigeformat `Kürzel — Name`, Hintergrundfarbe & Geführtes Update-Verfahren.**

### Geändert & Sicherheit
- **Nur Fiat beim `+`-Button** und **OWASP-Härtung** (`0o600`-Protokolle, `#RRGGBB`-Prüfung, AST-Limits, HTTPS- & 2-MB-Limits, CRLF-Schutz, Android R8/`allowBackup=false`) sowie Flutter-Chart-Parität & CI-Retries.

## [0.4.2] - 2026-12-14

### Behoben
- **Krypto-Verlaufsdiagramme (CoinGecko, Binance, Kraken, Yahoo Crypto)** inkl. Fiat→Krypto-Invertierung, Kraken-OHLC und Nicht-USD-Brücken.
- **Getrennte Diagrammfehler (`CC-HIST-002`), GTK-4-RAM-/Layout-Fix, konsistente Perioden & automatisches Einklappen bei `USD/USD`.**
- **Wise-Kleinbetrags-Fix (`1000.0`-Fallback) & sichtbare Gebührenzeile, `1h`/`24h`-Zeiträume & `coincalc-verify`.**

## [0.4.1] - 2026-12-14

### Hinzugefügt & Behoben
- **Android Kotlin Native App (`android_kotlin/`)**, In-App-Changelog in 6 Sprachen, einheitliches **Hilfe**-Menü, getrennte Update-Schalter, **Auto-Switch**, Quellen-Pille und sauberes Währungswechseln.

## [0.4.0] - 2026-12-14

### Hinzugefügt
- **13 Kryptowährungen & Stablecoins + `PEARL`**, Untereinheiten-Skalen (`sat`, `Gwei`, `lamport`, `litoshi`), **Zoom (`Ctrl + Scroll` / `Ctrl+0`)** und dynamische Fensterskalierung.

## [0.3.1] - 2026-12-14

### Hinzugefügt & Behoben
- **Banco Central do Brasil (PTAX)** & **Bank of Canada (`boc`)**, Links unter **Über** und stabiles Referenzverhalten bei Wise *„Mit Gebühr“*.

## [0.3.0] - 2026-12-14

### Hinzugefügt
- **Flutter-Multiplattform-App (`flutter_app/` für Android, iOS, Windows)**, MIT-Lizenz, 6-sprachige Dokumentation, Datenschutzhinweis und CI-Workflows.

## [0.2.0] - 2026-12-14

### Hinzugefügt
- **Fehlerberichterstattung (`CC-NET-001`..`CC-UI-004`, `mailto:`), optionale Sitzungsprotokolle (`persist_logs`), Feedback, Updater (`updater.py`), 6 Sprachen und Unit-Tests.**

## [0.1.0] - 2026-12-14

### Hinzugefügt
- **Native GTK 4 + Libadwaita Oberfläche** für Zorin OS / GNOME mit 2–4 Währungen, 6 Quellen, integriertem Rechner (`Ctrl+T`), **Cairo**-Diagrammen (`Ctrl+M`), Themen/Farben, 6 Sprachen und `.desktop`-Startern.
