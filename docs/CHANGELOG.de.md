🌐 [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | **Deutsch** | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)

# Changelog (Deutsch)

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
