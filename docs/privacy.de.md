🌐 [English](privacy.md) | [Português (Brasil)](privacy.pt-BR.md) | [Español](privacy.es.md) | **Deutsch** | [Français](privacy.fr.md) | [日本語](privacy.ja.md)

# Datenschutzerklärung von CoinCalc

Gilt für die CoinCalc-Apps 0.5.3. Stand: 23.12.2026.

CoinCalc hat keine Konten, keine Werbung und kein Nutzungs-Tracking. Die App braucht nie deine Kartennummer. Gib sie nirgendwo in der App ein.

## Was auf deinem Gerät bleibt

- Einstellungen, ausgewählte Währungen und der zuletzt eingegebene Betrag.
- Die Kartenauswahl unter Zahlen (Land, Kartennetzwerk, Anbieter und Produkt) und von dir eingegebene Kosten.
- Die letzten Kurse und der Katalog der Kartentarife mit früheren Kopien.
- Ein Protokoll der aktuellen Sitzung und nach einem Absturz eine Zusammenfassung des Fehlers. Protokolle bleiben nur dann über Sitzungen hinweg erhalten, wenn du das aktivierst. Sie werden dann nach 7 Tagen gelöscht, sofern du das Löschen nicht abschaltest.

Du entfernst diese Daten, indem du die App-Daten oder den Datenordner der App löschst.

## Was die App sendet

Jeder der folgenden Dienste erhält deine IP-Adresse, wie bei jeder Internetverbindung. Die meisten Anfragen enthalten Namen und Version der App.

- **Quellen für Kurse und Diagramme** (Yahoo Finance, AwesomeAPI, Frankfurter, Banco Central do Brasil, Bank of Canada, ExchangeRate-API, CoinGecko, Binance, Kraken): beim Aktualisieren von Kursen oder Diagrammen. Sie erhalten die Währungen und die Daten oder den Zeitraum.
- **Wise:** nur wenn du Wise auswählst. Der Dienst erhält die Währungen und einen Betrag: 1.000 oder im unten beschriebenen Fall den eingegebenen Betrag.
- **GitHub:** wenn die App nach Updates oder einem neuen Tarifkatalog sucht. GitHub erhält den Namen der angeforderten Datei. Der Katalog ist nach Währungen aufgeteilt. GitHub kann daher die Währung erkennen, aber weder den Anbieter noch die Karte. Beim Katalog-Download **Nur verwendete Währungen** zeigen die angeforderten Dateien, welche Währungen Sie verwenden.
- **Formspree:** nur wenn du in einem Feedback- oder Fehlerformular auf Senden tippst. Der Dienst erhält deine Nachricht, deine E-Mail-Adresse, falls du sie angibst, die App-Version und das System. Fehlerberichte enthalten außerdem die Quelle, die Währungen und das letzte Protokoll.

## Der an Wise gesendete Betrag

Die Gebühren von Wise hängen vom Betrag ab. Der eingegebene Betrag wird nur unter **Wechseln** gesendet, wenn Wise ausgewählt und **Mit Gebühr/Steuer** aktiviert ist. **Zahlen**, Diagramme und die Aktualisierung des Katalogs senden ihn nie.

Unter **Einstellungen → App-Verhalten → Wechselkurse** kannst du festlegen, dass die App vorher fragt oder den Betrag nie sendet. Sie fragt Wise dann nach 1.000 und berechnet die Gebühren anteilig.

## Protokolle in Fehlerberichten

Das Protokoll enthält Quellen, Währungen und Fehlermeldungen. Die App verbirgt den Pfad deines Benutzerordners und den an Wise gesendeten Betrag, entfernt aber sonst nichts. Wenn du aus der App ein GitHub-Issue öffnest, werden auch E-Mail-Adressen verborgen.

## Deine Wahlmöglichkeiten

- Kurse und Tarife nur auf Klick aktualisieren oder jedes Mal fragen lassen.
- Die Suche nach App-Updates abschalten.
- Die App offline nutzen, mit gespeicherten Daten oder eigenen Werten.

Jeder Dienst hat eine eigene Datenschutzerklärung. Bei Fragen kannst du ein Issue im [CoinCalc-Repository](https://github.com/TebaldiMaster/CoinCalc/issues) öffnen. Issues sind öffentlich, gib dort also keine persönlichen Daten an.
