🌐 [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | **Deutsch** | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)

# Changelog (Deutsch)

Alle wesentlichen Änderungen an **CoinCalc** werden in dieser Datei dokumentiert.

Das Format basiert auf [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
und dieses Projekt folgt [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## Hinweise (Warnings)

> Nicht umsetzbare Betriebssystembeschränkungen gemäß `WARNINGS.md`:
- **Android (`.apk`):** Außerhalb von Google Play blockiert Android stille APK-Updates ohne System-Installationsdialog; beim ersten Update führt CoinCalc zur Berechtigung und startet das `.apk` direkt.
- **iOS (`.ipa` Sideload):** Apples Sandbox verbietet direkte `.ipa`-Installation außerhalb des App Stores; CoinCalc zeigt ein Schritt-für-Schritt-Tutorial (`AltStore` / `SideStore` / `Sideloadly`, Erneuerung alle 7 Tage bei kostenlosen Konten) mit Link zu GitHub Releases.
- **macOS (`.dmg`) & Portables Windows (`.zip`):** Öffnet GitHub Releases zum Download statt stiller Ersetzung (`flatpak update` unter Linux Flatpak). Beim ersten Start unter macOS erlauben Sie die App unter **Systemeinstellungen → Datenschutz & Sicherheit → Dennoch öffnen**.

## [0.5.3] - Unveröffentlicht

### Neue Funktionen

- **Modi Wechseln und Zahlen:** Zahlen schätzt einen Kauf im Ausland mit der in jeder Währung gewählten Karte. Das **?** neben der Summe zeigt Kurs, Aufschlag des Kartenanbieters, Steuern, Vorteile, Quellen, Daten und fehlende Angaben.
- **Kaufdatum:** Gib unter Zahlen an, wann der Kauf stattfand. Die App nutzt den Kurs sowie die für diesen Tag erfassten Tarife und Steuern, zeigt das Datum des Kurses und fragt ohne Verlaufsdaten nach deinem Kurs. Beim Schließen der App wird das Datum wieder auf heute gesetzt.
- **Katalog der Kartentarife:** umfasst 62 Märkte und 38 Währungen, ist in der App enthalten und funktioniert offline. Ist ein Tarif unbekannt, zeigt die App eine Zwischensumme und nimmt eigene Werte an.
- **Aktualisierungseinstellungen:** Du legst fest, wann Kurse und Kartentarife aktualisiert werden, für alle Karten, eine Währung oder eine einzelne Karte. Du kannst prüfen, abbrechen und eine frühere Kopie des Katalogs wiederherstellen.
- **Katalog-Download:** Du wählst zwischen nur Änderungen (Standard), nur verwendeten Währungen oder dem vollständigen Katalog.
- **Datenschutz bei Wise:** Der eingegebene Betrag wird nur im Modus Wechseln mit aktivierter Option **Mit Gebühr/Steuer** an Wise gesendet. Du kannst vorher gefragt werden oder das Senden ganz ausschließen.
- **Datenschutzerklärung** in der App, unter der Lizenz, in sechs Sprachen.

### Verbesserungen und Korrekturen

- Wise wird nicht mehr automatisch als Ersatzquelle verwendet.
- Die Wise-Gebühren zeigen nur Steuern, die Wise nach eigenen Angaben erhebt, und enthalten die Steuer, die im Wise-Kurs für AED, INR, MXN und PHP fehlt.
- Fällt eine Quelle aus, nennt die App Quelle und Grund und bietet an, es erneut zu versuchen, die letzten gültigen Daten zu verwenden oder offline fortzufahren.
- **Hilfe** in drei Blöcken: Navigation, Updates und Diagnose (bisher unter Allgemein) und Informationen zur App. Das **?** im Hauptbildschirm öffnet auch **Über**.
- Wechselt eine Spalte von Krypto zurück zu Fiat und USD wird bereits verwendet, wählt die App zufällig eine andere freie Währung, statt USD zu wiederholen.
- **Linux, Windows, iOS und macOS:** Eine zweite auf Krypto umgestellte Spalte erhält eine andere Kryptowährung, statt BTC zu wiederholen.
- Die Schaltfläche **fx** kopiert die Formel mit Ergebnis und Währungskürzel, etwa `10+5 USD = 15 USD`. Unter Allgemein, beim App-Verhalten, lässt sich das Kürzel auf beiden Seiten, in jedem Term oder nur die Formel wählen.
- **Android, iOS und macOS:** **Automatisch aktualisieren** ist ausgegraut, bis die App in den offiziellen Stores ist. Die Suche nach Updates funktioniert weiterhin, manuell und beim Start.
- **Hilfe unter „Zahlen“ und zu Wise:** Jede Kostenposition zeigt jetzt den Betrag, auf den sie sich bezieht, und die Hilfe addiert die Teile bis zur Summe. Steuern zeigen Quelle, Gültigkeitsbeginn und Prüfdatum. Wenn CoinCalc eine Steuer auf die Wise-Gebühr addiert, erscheinen Gebühr und Steuer getrennt.
- **Zahlen:** Die Zeile unter dem Betrag zeigt jetzt nur die Teile der Summe, jeweils mit einem Kürzel wie **KUR**, **AUF** und **IOF**. Ihre Bedeutung, Kurs, Quelle, Datum und Hinweise stehen im **?** der Währung.
- **Kleine Kryptobeträge:** Liegt der Betrag unter den gewählten Nachkommastellen, wechselt die Einheit zur kleinsten, bei Bitcoin zum Beispiel **sat**. Sobald der Betrag passt, kehrt Ihre Einheit zurück. In den Einstellungen zum App-Verhalten lässt sich das abschalten.
- **Android, Windows, iOS und macOS:** Die zehn Fiatwährungen, die es nur unter Linux gab, sind jetzt verfügbar: CZK, HUF, ILS, AED, SAR, TWD, THB, IDR, MYR und PHP. Alle Apps haben dieselben 38.
- **Währungsnamen** erscheinen jetzt auf Spanisch, Deutsch, Französisch und Japanisch, und die Suche findet sie.
- **Windows und macOS:** Die Tasten des Rechners behalten in breiten Fenstern ihre Höhe, sodass das ganze Tastenfeld auf den Bildschirm passt.
- **Windows, macOS und iOS:** Die Währungen haben unter Windows Flaggen, und die Währungskarten sehen wie unter Linux und Android aus.
- **Windows:** Der Wallet-Bereich (Kursquelle und Transaktionsart) sieht jetzt wie unter Linux und Android aus.
- **Linux (Flatpak):** Die Desktop-Verknüpfung wird jetzt wirklich erstellt. Dafür kann das Paket auf den Desktop-Ordner zugreifen.
- **Android:** Die Beträge bleiben beim Hinzufügen oder Entfernen einer Währung nicht mehr leer.
- **Android und iOS:** Beim Öffnen des Diagramms scrollt der Bildschirm jetzt bis dorthin, im Hoch- und im Querformat.
- **Windows:** Die App bringt jetzt die benötigten Visual-C++-Bibliotheken und Stammzertifikate mit. Auf einem neu installierten Windows startete sie nicht oder aktualisierte die Kartentarife nicht.
- **Windows:** Die Quellenleiste und die Währungsfelder werden in mittelbreiten Fenstern nicht mehr abgeschnitten.
- **Linux:** Die App erkennt eine CoinCalc-Verknüpfung auf dem Desktop in jeder Schreibweise, etwa **COIN calc** oder **coin_calc**, und blendet die Schaltfläche zum Erstellen aus.
- Die Berechnung läuft auf allen Plattformen im gemeinsamen Rust-Kern (C-ABI 1.2).

## [0.5.2.1] - 2026-12-18

### Technische Umstellung

- Der gemeinsame Rust-Kern stellt die versionierte C-ABI 1.1 bereit. Linux nutzt GTK und Python, Android Jetpack Compose und Kotlin. Windows, macOS und iOS nutzen Flutter und Dart. Die Bedienelemente für Umtausch und Zahlung sind für v0.5.3 vorgesehen.
- Die Update-Suche prüft Betriebssystem, Kanal und Paketkompatibilität. Standardmäßig sucht sie nach stabilen Versionen. Die Release-Hinweise öffnen ein Formular mit vorausgefüllter Plattform, Version, Revision und Commit des Pakets.
- Die offizielle Verteilung der v0.5.2.1 für macOS und iOS steht noch aus. Die verlinkten Release-Seiten enthalten für v0.5.2.1 Installationshinweise und SHA-256-Prüfsummen. [Linux](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.5.2.1-r1) · [Android](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.5.2.1-r1) · [Windows](https://github.com/TebaldiMaster/CoinCalc/releases/tag/windows-v0.5.2.1-r1).

## [0.5.2] - 2026-12-16

### Implementierte Funktionen
- **Alle Plattformen:**
  - **Dynamische lokale Wise-Steuern & Dual-Abzug:** Paarabhängige Steuerkürzel (`IOF`, `GST / TCS`, `BSMV`, `Wise-Gebühr/-Steuer`), automatischer doppelter Echtzeitabzug auch nach Währungstausch (`⇄`), dynamischer Zeilenumbruch und **`?`**-Erklärungsdialog.
  - **3 Kopier-Aktionen pro Karte (Ergebnis, Formel `𝑓𝑥`, Zusammenfassung):** Stilisiertes **`𝑓𝑥` Formel kopieren** neben **Ergebnis kopieren** und **Zusammenfassung + Quelle kopieren**, inklusive Toast-Hinweisen mobil.
  - **10-Farben-Diagrammwähler in der Karte:** Undurchsichtiges **Farbe anpassen**-Menü in der 2. Karte (nur im Diagrammmodus) mit 10 unterschiedlichen Farben unabhängig von der UI-Akzentfarbe.
  - **Getrennte Diagramm-Quellenwahl & Kaskaden-Fallback:** Umschaltung auf **Manuell / Automatisch**-Menü, Synchronisationsabfrage (**Diagrammquelle mit Kursen synchronisieren**), Freischaltung der Kategorie-Zeitraumunion sowie eigenes **Diagrammquelle**-Menü unter dem Chart.
  - **Modales `?`-Hilfefenster & Duplikat-Schutz:** **`?`** öffnet ein modales Dialogfeld mit ausklappbaren **Tastenkürzeln**; bereits gewählte Währungen werden in Auswahllisten abgeblendet.
  - **7-Tage-Logbereinigung & Direkter Formspree-Versand:** Abhängiger Schalter **Logs nach 7 Tagen löschen** (standardmäßig aktiv) und vollständige Umstellung von `mailto:` auf Formspree (`https://formspree.io/f/xbgykaap`).
- **Desktop:**
  - **Linux (GTK 4):** Erststart-Abfrage und dynamischer Header-Button für **Desktop-Verknüpfung** plus Option zum Ausblenden (`desktop_shortcut.py`).
  - **Windows (GTK 4 & Flutter):** Echtzeitprüfung und Anlage einer Desktop-`.lnk`-Verknüpfung sowie beibehaltene Option im `.exe`-Installer.
  - **macOS (Flutter):** `~/Desktop/CoinCalc.app`-Verknüpfungshilfe und `/Applications`-Symlink im `.dmg`-Paket.
- **Mobil:**
  - **Alle Mobilgeräte:** **Zweispaltige Paaransicht** im Querformat, automatisches Scrollen zum Chart beim Öffnen des Diagrammmodus und kompakter **`Quellen`**-Dialog bei schmaler Portrait-Leiste.
  - **Android (Kotlin):** **Freier RGB/HSV-Farbwähler** mit WCAG-Kontrastprüfung, **physische Tastenkürzel** (`Ctrl+R`, `Ctrl+G`, `Ctrl+H`, `Ctrl+0`, `Ctrl+S`/`Ctrl+,`, `Ctrl++`/`Ctrl+-`) und **Absturzbericht-Dialog** beim nächsten Start (`CC-CRASH-001`).
  - **iOS (Flutter):** **Freier RGB/HSV-Farbwähler** mit Kontrastprüfung und globale Absturz-Erfassung.

### Verbesserungen & UX
- **Alle Plattformen:**
  - Formatierte Update-Vorschau mit **klickbaren Links**, klappbarem **Alles ansehen**, adaptiver Aktionsleiste (ohne `Warnings`), **Änderungen ansehen** nur für verpasste Versionen, max. 4 Kurzeinträgen in Einstellungen sowie präzisierter Bezeichnung in PT-BR/ES.
  - Zeitraumauswahl im automatischen Diagramm-Fallback-Modus korrigiert.

### Fehlerbehebungen
- **Alle Plattformen:**
  - Wise-Abzug nach `⇄`-Tausch, Entkopplung der Diagrammfarbe von der App-Akzentfarbe und schmale Mobil-Headerleiste korrigiert.

### Sicherheit & Datenschutz
- **Alle Plattformen:**
  - Einheitlicher **`CC-*`-Fehlerkatalog**, automatische E-Mail-/Token-Bereinigung in Logs, optionales Kontextfeld und externer **GitHub-Issues**-Fallback bei Formspree-Fehlern.

### Dokumentation & CI/CD
- **Alle Plattformen, Website & CI:**
  - `WARNINGS.md` & `ERRORS_GUIDE.md` erstellt, `MISSING_FEATURES.md` vollständig bereinigt, Website (`site/`) auf Formspree + automatische Fehlercode-Erkennung umgestellt und `.dmg`-`/Applications`-Symlink im macOS-CI ergänzt.

## [0.5.1] - 2026-12-16

### Implementierte Funktionen
- **Alle Plattformen:**
  - **Neue Diagramm-Zeiträume (`15d`, `3m`, `6m`):** **15 Tage**, **Quartal (`3m`)** und **Halbjahr (`6m`)** über alle unterstützten Quellen und 6 Sprachen hinzugefügt (`1h → 24h → Woche → 15 Tage → Monat → Quartal → Halbjahr → Jahr → Jahrzehnt → 15J → 20J → 30J → Benutzerdefiniert`).
  - **Einheitliches Diagrammsymbol & Einklappbare `?`-Hilfe:** Textschalter *„Einfach / Erweitert“* durch das Android-**Diagrammsymbol** mit Tooltip *„Diagramme anzeigen“* ersetzt (Modus in allen 6 Sprachen in **Diagramme** umbenannt) und **`?`-Hilfe**-Button zwischen Diagramme und Einstellungen ergänzt, um darunter ein einklappbares **Tastenkürzel**-Feld zu öffnen. *(Interaktive Tutorials auf der Roadmap.)*
- **Desktop:**
  - **Linux (GTK 4) & Windows / macOS (Flutter Desktop):**
    - Desktop-Kürzel `Ctrl+G` (Diagramme) und `Ctrl+H` (`?` Hilfe) hinzugefügt.
    - Rechner-Symbol aus der oberen Leiste entfernt und **im** fokussierten Betragsfeld platziert (`Manuell` Standard öffnet per Feldsymbol-Klick oder `Ctrl+T`; `Automatisch` öffnet bei Fokus und klappt außerhalb ein) sowie **`Einklappen ↑`**-Button unter dem Tastenfeld ergänzt.

### Verbesserungen & UX
- **Alle Plattformen:**
  - **Erststart-Standard `Jahr` & Einheitliches Rechner-Verhalten:** Erststart-Standardzeitraum von `Woche` auf **`Jahr` (`year`)** umgestellt und *„Rechner-Verhalten“* unter **Einstellungen → Allgemein → App-Verhalten** plattformübergreifend vereinheitlicht.
  - **Neu Strukturierte Einstellungen & Eindeutige Beschriftungen:** **Allgemein** in **App-Verhalten**, **Quellen und Diagramme** und **Updates und Diagnose** gegliedert; **Erscheinungsbild** in **Anzeigeverhalten** (*Sprache → Datumsformat → Zeitformat → Standard-Anzeigemodus → Währungsanzeige → Dezimalstellen → Zoom %*) und **Farben und Designs** aufgeteilt (doppelte Bezeichnung *„Benutzerdefinierte Farbe“* in **Benutzerdefinierte Akzentfarbe** und **Benutzerdefinierte Schriftfarbe** getrennt).
  - **Standardisierte Changelogs in 6 Sprachen:** Alle 5 übersetzten Changelogs (`pt_BR`, `es`, `de`, `fr`, `ja`) 1:1 an die englische Vorlage angeglichen (`coincalc-linux-changelog-standard`) und den Android-In-App-Changelog in 6 Sprachen lokalisiert.
- **Desktop:**
  - **Linux (GTK 4) & Windows / macOS (Flutter):** Web-Sprachleiste (`🌐 [...]`) und rohe relative Markdown-Links im Offline-Betrachter entfernt.

### Fehlerbehebungen
- **Alle Plattformen:**
  - **Korrektes 30-Jahre-Limit bei Yahoo (`30y`):** Nicht unterstütztes `30y` bei **Yahoo Finance** und **Yahoo Crypto** entfernt (Datenreihe erst ab Nov. 2003), sodass `30 Jahre` unter Option B sauber abgeblendet/deaktiviert bleibt.

### Leistung (Performance)
- **Alle Plattformen:**
  - **Echte 30-Jahre-Stückelung bei BCB PTAX (`30y`):** Abfragen von **BCB PTAX** in `<= 10`-Jahres-Fenster mit `$select=cotacaoVenda,dataHoraCotacao` unterteilt, um jede Antwort unter `2 MB` zu halten und echte **30 Jahre (1996–2026)** darzustellen.

## [0.5.0] - 2026-12-16

### Implementierte Funktionen
- **Alle Plattformen:**
  - **Langfristige Zeiträume (`15y`, `20y`, `30y`) & Benutzerdefiniert:** **15 Jahre**, **20 Jahre**, **30 Jahre** und **Benutzerdefiniert** bei Yahoo Finance, Yahoo Crypto, Frankfurter (seit 1999), BCB PTAX (`$top=15000`), Bank of Canada und Binance ergänzt; Wise-Diagramme erhalten, nicht unterstützte Zeiträume abgeblendet/deaktiviert (Option B).
  - **Manueller/Automatischer Diagramm-Quellenwechsel & Smart-Menü:** Option **Automatischer Diagramm-Quellenwechsel** unter **Einstellungen → Allgemein** (Standard: **Manuell**); fehlen im manuellen Modus Daten, sucht CoinCalc kostenlose Quellen und zeigt ein blickdichtes Dropdown nur mit verfügbaren Quellen (Wise-Kurse/Gebühren bleiben unverändert).
  - **Globale Sprachabhängige Datums- & Zeitformatierung:** Status-Zeitstempel, Diagrammachsen/Tooltips, Datumsauswahl und Sitzungslogs passen sich dynamisch an Sprache und neue **Erscheinungsbild**-Optionen an (**Datumsformat**: `Auto`, `Europäisch TT/MM/JJJJ`, `Amerikanisch MM/TT/JJJJ`; **Zeitformat**: `Auto`, `24 Stunden`, `12 Stunden AM/PM`).
- **Desktop:**
  - **Linux (GTK 4), Windows & macOS (Flutter):** Maskierte Eingabefelder mit gezeichneten `/` (`TT/MM/JJJJ` / `MM/TT/JJJJ`) synchronisiert mit integriertem Kalender-Popover.
- **Mobil (Mobile):**
  - **Android (Kotlin) & iOS (Flutter):** Native System-Datumsauswahldialoge für benutzerdefinierte Bereiche.

### Verbesserungen & UX
- **Alle Plattformen:**
  - **Strikte Datumsprüfung & Sortierung im Erscheinungsbild:** Bei `Startdatum >= Enddatum` erscheint ein roter Hinweis mit dünnem Rahmen passend zum Theme; `auto_fallback_source` auf Kurswerte beschränkt; **Währungsanzeige** als **1. Option** in **Erscheinungsbild** unter GTK 4, Flutter und Android Kotlin platziert.

## [0.4.4.1] - 2026-12-15 (Android)

### Verbesserungen & UX
- **Mobil (Mobile):**
  - **Android (Kotlin):** **Über**-Pop-up-Links (`Offizielle Website`, `GitHub`, `Flathub`, einklappbar `Weitere Plattformen`) als dicht gruppierte abgerundete Boxen im Libadwaita/Zorin-Stil neu gestaltet (`16.dp` außen / `6.dp` innen, `3.dp` Abstand) mit klar abgesetzter Oberfläche (`#242A38` dunkel / `#E7ECF5` hell). *(Linux & iOS bleiben auf `0.4.4`; Windows & macOS auf `0.4.3.2`.)*

### Fehlerbehebungen
- **Mobil (Mobile):**
  - **Android (Kotlin):** `opaqueSurface` für alle Glass-`surfaceContainer*`-Tokens und explizit blickdichte `containerColor` (`tonalElevation = 0.dp`) auf allen 9 Android-`DropdownMenu`-Popups (Zeitraum, Kopfzeilenquelle, Einstellungen) gesetzt, während Glass-Karten transparent bleiben.

## [0.4.4] - 2026-12-15 (Linux, Android & iOS)

### Implementierte Funktionen
- **Desktop:**
  - **Linux (GTK 4):** Schalter **Automatischen Kontrast beibehalten** in **Erscheinungsbild** (Standard aktiv) hinzugefügt; passt Karten, Rahmen, gedimmten Text und Vordergrundkontrast (`WCAG >= 4.2:1`) automatisch für benutzerdefinierte helle/dunkle Hintergründe an.
- **Mobil (Mobile):**
  - **Android (Kotlin):** Schalter **Automatischen Kontrast beibehalten** in **Erscheinungsbild** (Standard aktiv) für `WCAG >= 4.2:1` Kontrast auf Glass-/eigenen Hintergründen hinzugefügt.

### Verbesserungen & UX
- **Desktop:**
  - **Linux (GTK 4):** Changelog mit Pango-Markup (Überschriften, Fett/Kursiv, Inline-Code, Listen, Links) sauber gerendert, Lizenzansicht auf scrollbare `Gtk.TextView` ohne Vorab-Markierung umgestellt und blaue Akzentfärbung auf der Zeile **Weitere Plattformen** in Über entfernt.
- **Mobil (Mobile):**
  - **Android (Kotlin) & iOS (Flutter):** Pfeil des mobilen **Einklappen**-Buttons nach oben (`↑`) ausgerichtet. *(Isolierte `v0.4.4`-Releases für Linux, Android und iOS; Windows und macOS bleiben auf `0.4.3.2`.)*

### Fehlerbehebungen
- **Mobil (Mobile):**
  - **Android (Kotlin):** Modales **Über**-`AlertDialog` (wie Lizenz & Changelog) mit Raster-PNG `R.drawable.ic_launcher_fg` wiederhergestellt, um Compose-Adaptive-Icon-XML-Absturz zu beheben.

## [0.4.3.2] - 2026-12-15

### Implementierte Funktionen
- **Alle Plattformen:**
  - **Aktuell-Benachrichtigung:** Explizite Meldung mit aktueller Versionsnummer, wenn keine neuere Version vorliegt.
- **Mobil (Mobile):**
  - **Android (Kotlin) & iOS (Flutter):** Unterer **Einklappen**-Button am Tastenfeld, Ausblenden beim Tippen außerhalb von Eingabefeldern und eigene In-App-**Über**-Seite mit Zurück-Pfeil (`←`) neben Website, GitHub, Flathub und weiteren Plattformen.

### Verbesserungen & UX
- **Alle Plattformen:**
  - **Präzisere Quellenwechsel-Texte (PT-BR & ES):** `auto_fallback` in Portugiesisch auf *„Trocar fonte de cotação automaticamente“* und Spanisch auf *„Cambiar fuente de cotización automáticamente“* präzisiert (Französisch unverändert).
  - **Robuste Update-Prüfung:** Direkter GitHub-Releases-Web-Redirect-Fallback gegen falsche API-Rate-Limit-Fehler.
- **Desktop:**
  - **Windows & macOS (Flutter):** `buildTheme` aktualisiert, sodass benutzerdefinierte Schriftfarben auch Symbole und Nebenbeschriftungen färben.
- **Mobil (Mobile):**
  - **Android (Kotlin):** `LocalContentColor` im Root-`Scaffold` gesetzt (Pfeil `⇄`, *„Mit Gebühren (Wise)“*, Topbar-Icons folgen Thema/Schriftfarbe) und Einstellungsdialoge **100 % blickdicht** gemacht.
  - **iOS (Flutter):** Benutzerdefinierte Schriftfarbe auf Symbole und Sekundärtexte über `buildTheme` angewendet.

### Fehlerbehebungen
- **Desktop:**
  - **Linux (GTK 4):** Währungstausch (`⇄`) aktualisiert jetzt auch das Diagramm im erweiterten Modus.
  - **Windows & macOS (Flutter):** `getPairRate()` und Tausch (`⇄`) korrigiert: oberster Wert bleibt fest, Skalen werden getauscht, untere Felder sofort neu berechnet und Wise-Gebühren erneuert.
- **Mobil (Mobile):**
  - **Android (Kotlin) & iOS (Flutter):** `getPairRate()` und Tausch (`⇄`) korrigiert (oberster Betrag fix, Skalentausch, sofortige Neuberechnung & Wise-Aktualisierung).

## [0.4.3.1] - 2026-12-15

### Implementierte Funktionen
- **Alle Plattformen:**
  - **Offizielle Website & Dynamisches Menü „Weitere Plattformen“ in Über:** Klickbarer **Website**-Link (`https://tebaldimaster.github.io/CoinCalc/`) über GitHub und einklappbares Menü **Weitere Plattformen**, das die aktive Plattform ausblendet und direkt auf Downloads verweist.

### Verbesserungen & UX
- **Desktop:**
  - **Linux (GTK 4):** Zusätzlicher unterer Abstand und automatische dynamische Höhenanpassung beim Öffnen/Schließen von **Weitere Plattformen**.

## [0.4.3] - 2026-12-15

### Implementierte Funktionen
- **Alle Plattformen:**
  - **Einheitliches App-Icon, Format `Kürzel — Name` & Hintergrundfarbe:** Desktop-[`assets/coincalc.svg`](../assets/coincalc.svg) für alle Plattformen als `.png`, `.ico` und Android `mipmap-*` gerendert; Standardanzeige **`Kürzel — Name`** konfigurierbar (*Nur Kürzel*, *Kürzel & Name*, *Nur Name*) sowie **Hintergrundfarbe** (`Auto / Benutzerdefiniert`).
  - **Start-Update-Popup & Fehlerwiederherstellung:** Start-Dialog (**Jetzt aktualisieren**, **Später erinnern**, **Abbrechen**), Einstellungsbanner (**aktuell → neu**, Kurzzusammenfassung, **Änderungen ansehen**) und Fehlerwiederherstellung (**Fehler melden**, **Erneut versuchen**).
- **Desktop:**
  - **Windows & macOS (Flutter):** Verlaufsdaten für `bcb`, `boc`, `kraken` und `yahoo_crypto` samt interaktiven Tooltips in Flutter ergänzt.
- **Mobil (Mobile):**
  - **Android (Kotlin):** **Glass**-Standarddesign (inspiriert von Semifusa Android Player mit Leuchteffekten, milchigen Karten und Reitern **Allgemein**, **Erscheinungsbild**, **Hilfe**), **Erweiterter Modus + Canvas-Diagramme** (`Min`/`Max`/`Var %`, deaktivierte Zeiträume), 28 Fiat + 13 Krypto mit Suche, Tausch, Kopien, Offline-Cache, Logs, Quellen (`Yahoo`, `AwesomeAPI`, `BCB`, `BoC`, `Kraken`), mobiler Umschalter **Interner Rechner vs. Ziffernblock**, deutliche Ränder an Währungsknöpfen und geführter APK-Installationsablauf.
  - **iOS (Flutter):** Umschalter **Interner Rechner vs. Ziffernblock**, sichtbare Ränder an Währungsknöpfen, `bcb`/`boc`/`kraken`/`yahoo_crypto`-Diagramme und Sideload-Update-Anleitung.

### Verbesserungen & UX
- **Alle Plattformen:**
  - **Nur Fiat beim `+`-Hinzufügen:** `+` fügt nie automatisch Krypto hinzu und wechselt nicht berechenbare Fiat-Währungen sauber auf berechenbare.

### Sicherheit & Datenschutz
- **Alle Plattformen:**
  - **OWASP-Härtung:** Private `0o600`-Logs (kein `/tmp`), strikte `#RRGGBB`-Prüfung, AST-Rekursions-/Exponentenlimits, HTTPS-Zwang + Redirect-/`2-MB`-Limits und CRLF-Bereinigung in `reply_email`.
- **Mobil (Mobile):**
  - **Android (Kotlin):** R8-Code-Schrumpfung, `allowBackup="false"`, `usesCleartextTraffic="false"` und `network_security_config.xml`.

### Dokumentation & CI/CD
- **Alle Plattformen, Web & CI:** `MISSING_FEATURES.md`-Paritätsliste und Wiederholungsschleifen bei Release-Asset-Uploads ergänzt.

## [0.4.2] - 2026-12-14

### Implementierte Funktionen
- **Desktop:**
  - **Linux (GTK 4) & Windows / macOS (Flutter):** **Kraken**-OHLC-Verläufe (`Tag`, `Woche`, `Monat`, `Jahr`) und Zeitraum **`Stunde (1h)`** integriert.
  - **Linux (GTK 4):** Interne Core-Features-Checkliste, automatische Xvfb-Screenshots ([`tests/capture_screenshots.py`](../tests/capture_screenshots.py)) und `coincalc-verify`-Skill ergänzt.

### Fehlerbehebungen
- **Alle Plattformen:**
  - **Wise Kleinbeträge & Abzugsanzeige:** Wiederholung mit `1000.0` pro Zielwährung unterhalb des Wise-Minimums (kein fälschliches `auto_fallback_source`), eigene Zeile **„Mit Gebühren“** mit Betrag & Prozent (`-Symbol Wert (-Pct%)`) sowie Operatorrangfolge in `fetch_combined_rates` korrigiert.
- **Desktop:**
  - **Linux (GTK 4) & Windows / macOS (Flutter):**
    - **CoinGecko**- & **Binance**-Verläufe für **Fiat → Krypto** per automatischer Invertierung korrigiert, **Yahoo Finance (Crypto)** für Nicht-USD-Fiat über `{CRYPTO}-USD` + `USD{FIAT}=X` verbrückt und automatischen Diagramm-Fallback aktiviert (`PEARL -> BRL`).
    - **`Tag (24h)`** mit `range=2d` und `1h`/`24h`-Schnitten am letzten Marktpunkt gegen `CC-HIST-002` außerhalb der Handelszeiten abgesichert; Krypto-Zeitstempelabgleich, Cairo-`NaN`-Schutz und Antworttypschutz in Binance/Kraken/CoinGecko.
    - Diagrammfehler öffnen eigenes `CC-HIST-002`-Fenster bei fortlaufender Live-Umrechnung; konsistente Menü-Sperren ohne Flackern; Wechsel auf `USD → USD` im erweiterten Modus klappt sauber in den einfachen Modus zurück.
  - **Linux (GTK 4):** GTK-4-Layout-/RAM-Schleife beim Zuklappen mit Krypto behoben (`NEVER`-Scrollpolicy, Ellipsis, Sofortkollaps, skalierte Basishöhe) und saubere Größenanpassung für Rechner (`Ctrl+T`) & Diagramm (`Ctrl+M`) sichergestellt.

## [0.4.1] - 2026-12-14

### Implementierte Funktionen
- **Alle Plattformen:**
  - **In-App-Changelog & Vereinte Hilfe (`Einstellungen → Hilfe`):** **Changelog** in 6 Sprachen, klickbares **Über** und gebündelte Hilfe (**Über**, **Tastenkürzel**, **Feedback senden**, **Nach Updates suchen**, **Lizenz**, **Changelog**).
  - **Getrennte Update-Optionen & Auto-Quellenwechsel:** *Automatisch suchen* von *Automatisch aktualisieren* getrennt und `auto_fallback_source` standardmäßig aktiviert (z. B. CoinGecko für `PEARL`).
- **Desktop:**
  - **Linux (GTK 4) & Windows / macOS (Flutter):** `[Fiat | Krypto]`-Schalter und Quellenmenü in abgerundeter Pille vereint.
- **Mobil (Mobile):**
  - **Android (Kotlin):** Erste native **Android-Kotlin-Version** (Jetpack Compose / Material You mit dynamischen Systemfarben, `[Fiat | Krypto]`-Pille, 2–4 Währungen, Untereinheiten, Formelrechner und `mailto:`-Berichte).

### Fehlerbehebungen
- **Alle Plattformen:** Synchronisierte Quellenansicht beim Währungswechsel, Bereinigung veralteter Skalen, sofortige Neuberechnung und `CC-SRC-003`/`CC-NET-001`-Fehlerdialog.

### Dokumentation & CI/CD
- **Mobil, Web & CI:** `.github/workflows/build-android-kotlin.yml` für automatisierte APK-Builds eingerichtet.

## [0.4.0] - 2026-12-14

### Implementierte Funktionen
- **Desktop:**
  - **Linux (GTK 4) & Windows (Flutter):** 12 etablierte Kryptowährungen & Stablecoins + **Pearl (`PEARL`)**, parallele Krypto-Anbieter (**CoinGecko**, **Binance**, **Kraken**, **Yahoo Crypto**), Spaltenschalter **Fiat | Krypto**, Untereinheiten (`sat`, `Gwei`, `lamport`, `litoshi`), `Ctrl + Scroll`-Zoom (`75%–150%`), `Ctrl+0`, dynamische Fensterskalierung und ~4–5 pt größere Live-Formelvorschau.

## [0.3.1] - 2026-12-14

### Implementierte Funktionen
- **Desktop (Linux GTK 4 & Windows Flutter):** Umbennung zu **Banco Central do Brasil (PTAX)**, neuer **Bank of Canada** (`boc`) Anbieter über Valet API (`Woche`, `Monat`, `Jahr`, `Jahrzehnt`), klickbarer **Tebaldi**-Link zu GitHub und sichtbare **GitHub**-, **Flathub**- sowie **Mobile**-Einträge.

### Fehlerbehebungen
- **Desktop (Linux GTK 4 & Windows Flutter):** Umschalten von Wise **Mit Gebühren** hält das 1. Feld fest und berechnet nur Felder 2 bis N neu.

## [0.3.0] - 2026-12-14

### Implementierte Funktionen
- **Alle Plattformen:** MIT-[LICENSE](../LICENSE), interaktiver **Lizenz**-Betrachter in **Hilfe** und **Datenschutz**-Hinweis (keine Hintergrund-Telemetrie).
- **Desktop (Windows) & Mobil (Android & iOS):** Plattformübergreifende **Flutter**-App (`flutter_app/`, Material 3) mit voller Parität (2–4 Währungen, 6 Quellen inkl. Wise, Rechner, `fl_chart`-Diagramme, 6 Sprachen, Offline-Cache, `mailto:`-Bericht, Logs).

### Verbesserungen & UX
- **Desktop (Linux GTK 4 & Windows):** `coincalc/logger.py` auf `tempfile.gettempdir()` umgestellt.

### Dokumentation & CI/CD
- **Alle Plattformen, Web & CI:** 6-sprachige READMEs/Changelogs und Workflows `build-windows.yml` / `build-flutter.yml`.

## [0.2.0] - 2026-12-14

### Implementierte Funktionen
- **Desktop (Linux GTK 4):**
  - Strukturierte Fehlercodes (`CC-NET-001`, `CC-HIST-002`, `CC-SRC-003`, `CC-UI-004`), Dialog **Fehler melden** mit optionaler Antwort-E-Mail und `mailto:`-Protokollanhang.
  - Temporäre & dauerhafte Logs (`/tmp/coincalc-session.log`, `data/coincalc.log`, `persist_logs`, `sys.excepthook`-Crash-Erfassung), **Feedback senden**, **Nach Updates suchen** (`updater.py` für Releases, `.deb`, Flathub), `auto_update`, 6 Sprachen und Unit-Tests.

## [0.1.0] - 2026-12-14

### Implementierte Funktionen
- **Desktop (Linux GTK 4 + Libadwaita):**
  - Native Zorin-OS-/GNOME-Oberfläche mit Start-Aktualisierung (`Ctrl+R`), JSON-Offline-Cache, 2–4 Spalten (`+`/`×`, Suche mit Flaggen, Tausch `⇄`, 1-Klick-Kopieren), 6 Fiat-Quellen (inkl. Wise mit IOF/Gebühren), sicherer AST-Mathematikrechner (`Ctrl+T`), **Einfacher** & **Erweiterter Modus** (`Ctrl+M`, Cairo-Diagramme mit `Min`/`Max`/`Var %` & Tooltips), **Einstellungen** (`Ctrl+,` / `Ctrl+S`), `coincalc.svg`-Icon und `.desktop`-Starter.
