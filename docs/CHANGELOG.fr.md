🌐 [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | **Français** | [日本語](CHANGELOG.ja.md)

# Changelog (Français)

Toutes les modifications notables de **CoinCalc** sont documentées dans ce fichier.

Le format s'appuie sur [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
et ce projet respecte [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.5.1] - 2026-12-16

### Corrigé & Ajouté (Toutes Plateformes : Linux GTK 4, Flutter & Android Kotlin)
- **Correction Réelle des 30 Ans (`30y`) :** Découpage des requêtes historiques **BCB PTAX** en fenêtres de `10` ans avec `$select=cotacaoVenda,dataHoraCotacao` sous `2 Mo` afin d'afficher de vrais **30 ans (1996–2026)** ; suppression de `30y` non pris en charge sur **Yahoo Finance** et **Yahoo Crypto** (séries démarrant en nov. 2003), grisant et désactivant proprement `30 ans` selon l'Option B.
- **Nouvelles Périodes (`15d`, `3m`, `6m`) & Valeur Initiale `Année` :** Ajout de **15 jours**, **Trimestre (`3m`)** et **Semestre (`6m`)** sur toutes les sources compatibles et dans les 6 langues (`1h → 24h → Semaine → 15 jours → Mois → Trimestre → Semestre → Année → Décennie → 15 ans → 20 ans → 30 ans → Personnalisé`), et passage de la période par défaut initiale de `Semaine` à **`Année` (`year`)**.
- **Icône Graphiques Unifiée (`Ctrl+G`) & Aide Rétractable (`?` / `Ctrl+H`) :** Remplacement du bouton texte *« Simple / Avancé »* par l'**icône graphique** avec infobulle *« Afficher les graphiques »* (`Ctrl+G` sur ordinateur ; mode *Avancé* renommé **Graphiques** dans les 6 langues) ; ajout du bouton **`?` Aide** entre Graphiques et Paramètres (infobulle `Aide`, `Ctrl+H` sur ordinateur) ouvrant juste en dessous le panneau rétractable **Raccourcis**. *(Tutoriels interactifs prévus pour `v0.8.0`.)*
- **Comportement Unifié de la Calculatrice & Icône Interne :** Option **Comportement de la calculatrice** unifiée sous **Paramètres → Général → Comportement de l'app** ; sur ordinateur (GTK 4 & Flutter Desktop), suppression du bouton supérieur, affichage de l'icône **dans** le champ actif (`Manuel` par défaut au clic sur l'icône ou `Ctrl+T` ; `Automatique` ouvre au focus et se réduit hors champ) et ajout du bouton **`Réduire ↑`** sous le pavé.
- **Paramètres Réorganisés & Libellés Clairs :** Onglet **Général** structuré en **Comportement de l'app**, **Sources et Graphiques** et **Mises à jour et diagnostics** ; onglet **Apparence** structuré en **Comportement d'affichage** (*Langue → Format de date → Format de l'heure → Mode d'affichage par défaut → Affichage des devises → Décimales → Zoom %*) et **Couleurs et thèmes** (distinction des libellés en **Couleur d'accentuation personnalisée** et **Couleur de police personnalisée**).
- **Standard Linux du Changelog dans les 6 Langues :** Définition de `CHANGELOG.md` (anglais) comme modèle structurel 1:1 (`coincalc-linux-changelog-standard`), suppression de la barre web `🌐 [...]` et des liens relatifs bruts dans le lecteur Linux GTK 4 (et Flutter), alignement 1:1 des 5 Changelogs traduits et localisation complète du Changelog Android Kotlin dans les 6 langues.

## [0.5.0] - 2026-12-16

### Ajouté & Amélioré (Toutes Plateformes : Linux GTK 4, Flutter & Android Kotlin)
- **Périodes à Long Terme (`15y`, `20y`, `30y`) & Plage Personnalisée :** Prise en charge de **15 ans**, **20 ans**, **30 ans** et **Plage personnalisée** sur Yahoo Finance, Yahoo Crypto, Frankfurter (depuis 1999), BCB PTAX (`$top=15000`), Bank of Canada et Binance tout en préservant l'affichage graphique avec Wise et en désactivant les périodes non supportées (Option B).
- **Saisie de Dates Adaptée & Validation Stricte :** Champs avec barres `/` dessinées (`JJ/MM/AAAA` / `MM/JJ/AAAA`) et calendrier intégré sur ordinateur ; sélecteur natif système sur Android/iOS. Un message rouge à bordure fine s'affiche si `Date de début >= Date de fin`.
- **Changement de Source Graphique Manuel/Auto & Menu Intelligent :** Option **Changement de source des graphiques** (**Manuel** par défaut) dans **Général**, limitant le basculement automatique aux cotations et sondant les sources gratuites via une liste déroulante opaque.
- **Format Global Date & Heure :** Horodatages, axe X/infobulles, sélecteurs et journaux suivent dynamiquement la langue et les réglages d'**Apparence** (**Format de date** / **Format de l'heure**).
- **Ordre dans Apparence :** **Affichage des devises** déplacé en **1re position** sur toutes les plateformes.

## [0.4.4.1] - 2026-12-15 (Android)

### Corrigé & Amélioré (Android Kotlin Uniquement)
- **Menus Déroulants 100 % Opaques Partout :** `opaqueSurface` pour `surfaceContainer*` et `containerColor` opaque explicite (`tonalElevation = 0.dp`) sur les 9 `DropdownMenu` Android tout en gardant les cartes givrées.
- **Boutons « À propos » Arrondis Style Zorin / Libadwaita :** Refonte des liens de la fenêtre **À propos** en cartes groupées légères et arrondies (`16.dp` / `6.dp`). *(Linux & iOS restent en `0.4.4` ; Windows & macOS en `0.4.3.2`.)*

## [0.4.4] - 2026-12-15

### Ajouté & Corrigé (Linux GTK 4, Android Kotlin & iOS)
- **Contraste Automatique Adaptatif (Linux GTK 4 & Android) :** Option **Maintenir le contraste automatique** (`WCAG >= 4.2:1`) activée par défaut sous **Apparence**.
- **Journal Markdown, Licence non présélectionnée & Menu neutre (Linux GTK 4) :** Mise en forme Pango complète, `Gtk.TextView` sans sélection initiale et palette uniforme sur **Autres plateformes**.
- **Pop-up À propos sans plantage (Android) & flèche ↑ Réduire (Android & iOS).**

## [0.4.3.2] - 2026-12-15

### Corrigé & Amélioré (Toutes Plateformes)
- **Libellés explicites PT-BR & ES**, **couleurs dynamiques texte/icônes & Paramètres 100 % opaques**, **recalcul fiable au clic sur Inversion (`⇄`)**, **clavier rétractable avec toucher extérieur**, **page À propos dédiée** et **vérification de mises à jour résiliente**.

## [0.4.3.1] - 2026-12-15

### Ajouté & Amélioré
- **Site Officiel & Menu Déroulant « Autres plateformes » dans À propos (GTK 4, Flutter & Android Kotlin)** et redimensionnement dynamique GTK 4.

## [0.4.3] - 2026-12-15

### Ajouté
- **Icône Unifiée (`assets/coincalc.svg`)**, **Parité Android Kotlin & thème Glassmorphism + graphiques Canvas**, **Saisie Mobile & bordures visibles**, **Format `Code — Nom` & arrière-plan personnalisable**, **Flux de mise à jour complet & guide iOS**.

### Modifié & Sécurité
- **Bouton `+` Fiduciaire Uniquement**, **Durcissement OWASP** (journaux `0o600`, validation `#RRGGBB`, limites AST/2 Mo, HTTPS strict, R8/`allowBackup=false`), **Parité graphique Flutter & CI**.

## [0.4.2] - 2026-12-14

### Corrigé
- **Graphiques historiques crypto (CoinGecko, Binance, Kraken OHLC, Yahoo Crypto)**, **erreurs distinctes (`CC-HIST-002`)**, **stabilité RAM/redimensionnement GTK 4**, **cohérence des périodes & repli auto `USD/USD`**, **Wise petits montants (`1000.0`) & ligne de frais**, **périodes `1h` / `24h` & `coincalc-verify`**.

## [0.4.1] - 2026-12-14

### Ajouté & Corrigé
- **Portage Android Kotlin (`android_kotlin/`)**, **Changelog intégré 6 langues & Aide unifiée**, **Préférences de mise à jour séparées**, **Bascule auto de source** et **Pilule `[Fiduciaire | Crypto]`**.

## [0.4.0] - 2026-12-14

### Ajouté
- **13 Cryptomonnaies & Stablecoins + `PEARL`**, **Échelles (`sat`, `Gwei`, `lamport`, `litoshi`)**, **Zoom (`Ctrl + Scroll` / `Ctrl+0`)** et mise à l'échelle dynamique.

## [0.3.1] - 2026-12-14

### Ajouté & Corrigé
- **Banco Central do Brasil (PTAX)** & **Bank of Canada**, liens **À propos** et référence fixe sur **Wise Avec taxe**.

## [0.3.0] - 2026-12-14

### Ajouté
- **Application Flutter (`flutter_app/` — Android, iOS, Windows)**, Licence MIT, docs 6 langues, confidentialité et workflows CI/CD.

## [0.2.0] - 2026-12-14

### Ajouté
- **Diagnostic (`CC-NET-001`..`CC-UI-004`, `mailto:`)**, **Journaux persistants (`persist_logs`)**, **Avis, `updater.py`, Traductions (6 langues) & Tests unitaires**.

## [0.1.0] - 2026-12-14

### Ajouté
- **Interface Native GTK 4 + Libadwaita (Zorin OS / GNOME)** : 2–4 devises, cache hors ligne, 6 sources dont Wise, calculatrice (`Ctrl+T`), graphiques **Cairo** (`Ctrl+M`), thèmes, 6 langues et lanceurs `.desktop`.
