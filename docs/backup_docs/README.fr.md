<div align="center">

🌐 [English](../README.md) | [Português (Brasil)](README.pt-BR.md) | [Español](README.es.md) | [Deutsch](README.de.md) | **Français** | [日本語](README.ja.md)

<sub>Changelog: [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)</sub>

# CoinCalc

**Calculatrice de devises et suivi des taux de change natif en GTK 4 & Libadwaita pour Linux.**

[![Version](https://img.shields.io/badge/version-0.5.1-blue.svg)](CHANGELOG.fr.md)
[![Licence : MIT](https://img.shields.io/badge/Licence-MIT-green.svg)](../LICENSE)
[![Python](https://img.shields.io/badge/Python-3.10%2B-3776AB.svg)](https://www.python.org/)
[![GTK4](https://img.shields.io/badge/GTK-4-4A86CF.svg)](https://gtk.org/)
[![Libadwaita](https://img.shields.io/badge/Libadwaita-1.5%2B-3584E4.svg)](https://gnome.pages.gitlab.gnome.org/libadwaita/)

</div>

---

## Objectif

**CoinCalc** s'intègre naturellement à Zorin OS et GNOME pour offrir des conversions rapides et précises, l'estimation des frais **Wise** et l'analyse graphique des taux historiques.

## Fonctionnalités

- **Convertisseur Multi-Devises (2 à 4 Colonnes) :** Jusqu'à 4 devises simultanées (`+` / `×`), édition bidirectionnelle, inversion adjacente (`⇄`) et sauvegarde des dernières devises.
- **Sources Simultanées (Fiduciaire + Crypto) :** **Wise** (avec frais/taxes), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (BCE)**, **Banco Central do Brasil (PTAX)**, **Bank of Canada**, **Open ExchangeRate-API** + **CoinGecko**, **Binance**, **Kraken** et **Yahoo Finance (Crypto)** pour 12 cryptos/stablecoins + **Pearl (`PEARL`)**, avec échelles (`sat`, `Gwei`, `lamport`, `litoshi`) et basculement automatique de source.
- **Zoom & Mise à l'échelle Dynamique :** `Ctrl + Scroll`, `Ctrl+0`, pourcentage dans Apparence et adaptation à la fenêtre.
- **Multiplateforme :** Linux GTK 4, **Flutter** (`flutter_app/`) et **Android Natif Kotlin / Jetpack Compose** (`android_kotlin/`).
- **Calculatrice Intégrée :** Expressions mathématiques (`150 + 45`, `200 * 1.15`, `%`), icône intégrée au champ actif sur ordinateur (**Manuel** / **Automatique**) et bouton **`Réduire ↑`** (`Ctrl+T`).
- **Modes Simple & Graphiques (`Ctrl+G`) & Aide (`?` / `Ctrl+H`) :** Graphique **Cairo** (**1h**, **24h**, **Semaine**, **15 jours**, **Mois**, **Trimestre**, **Semestre**, **Année** [par défaut], **Décennie**, **15a**, **20a**, **30a** [1996–2026 via BCB PTAX], **Personnalisé** avec calendrier ordinateur / sélecteurs mobiles & contrôle `Début < Fin`), **bascule Manuelle/Auto de source graphique + liste intelligente**, Min, Max, Variation (`%`) et infobulle au survol.
- **Personnalisation (`Ctrl+,` / `Ctrl+S`) :** 2 à 10 décimales, thème **Glass** (Android)/Système/Clair/Sombre, couleurs d'accent, police et arrière-plan, **Contraste automatique (`WCAG >= 4.2:1`)**, **Format de date et d'heure** adapté à la langue, format **`Code — Nom`**, saisie mobile (**calculatrice interne vs clavier numérique**), onglets réorganisés **Général** et **Apparence**, **À propos** avec Site officiel et **Autres plateformes**, Changelog 6 langues et mises à jour guidées.
- **Diagnostic & Avis :** Codes d'erreur (`CC-NET-001`), journaux de session optionnels et envoi par e-mail.

## Technologies Utilisées

- **Python 3, GTK 4 & Libadwaita (`PyGObject`), Cairo (`pycairo`), CSS & SVG :** Édition native Linux et Windows GTK 4 (`PyInstaller`).
- **Dart & Flutter (`flutter_app/`) :** Builds **Material You (Material 3)** pour **Windows**, **iOS** et **macOS** (`fl_chart`, `http`, `shared_preferences`, `url_launcher`).
- **Kotlin & Jetpack Compose (`android_kotlin/`) :** Application Android native avec thème **Glassmorphism**, graphiques `Canvas`, `FileProvider` et R8/ProGuard (`Gradle`).
- **HTML5, CSS3 & JavaScript (`site/`) :** Site officiel sur GitHub Pages.
- **Empaquetage & CI/CD :** `.deb`, `.flatpak`, **Inno Setup** (`.exe`), `.ipa`, `.dmg`, SVG/PNG/ICO et **GitHub Actions**.

## Installation sur Linux

### Option 1 : Paquets / Binaires Prêts à l'Emploi
- **Ubuntu / Zorin OS / Debian (`.deb`) :** `sudo apt install ./coincalc_0.2.0_all.deb`
- **Flatpak :** `flatpak install flathub com.tebaldi.CoinCalc`

### Option 2 : Depuis les Sources
1. **Installer les dépendances :**
   - Ubuntu/Debian/Zorin : `sudo apt install -y git python3 python3-gi python3-cairo gir1.2-gtk-4.0 gir1.2-adw-1`
   - Fedora : `sudo dnf install -y git python3 python3-gobject python3-cairo gtk4 libadwaita`
   - Arch : `sudo pacman -S --needed git python python-gobject python-cairo gtk4 libadwaita`
2. **Cloner et exécuter :**
   ```bash
   git clone https://github.com/VOTRE_COMPTE/CoinCalc.git ~/.CoinCalc
   cd ~/.CoinCalc && python3 main.py
   ```

## Raccourcis Clavier

| Raccourci | Action |
| :--- | :--- |
| `Ctrl+R` | Actualiser les taux |
| `Ctrl+G` | Basculer Simple / Graphiques |
| `Ctrl+H` | Afficher / masquer l'Aide (Raccourcis) |
| `Ctrl+T` | Afficher / masquer la calculatrice |
| `Ctrl + Scroll` / `Ctrl+0` | Zoom (+ / - / 100%) |
| `Ctrl+,` / `Ctrl+S` | Ouvrir les Paramètres |

## Commentaires & Signalement de Bugs

Vos retours sont précieux ! [Ouvrez une *issue* sur GitHub](https://github.com/TebaldiMaster/CoinCalc/issues/new) ([voir les issues](https://github.com/TebaldiMaster/CoinCalc/issues)), utilisez l'onglet de retour sur [tebaldimaster.github.io/CoinCalc](https://tebaldimaster.github.io/CoinCalc/) ou dans l'application **Paramètres → Aide → Envoyer un avis** / **Signaler l'erreur**.

## Confidentialité

**CoinCalc** ne collecte aucune télémétrie automatique ni donnée personnelle en arrière-plan.
Les **seules** données recueillies concernent exclusivement les **rapports d'erreurs/plantages et les avis**, et **cela reste entièrement optionnel** — rien n'est envoyé automatiquement. Un brouillon d'e-mail (`mailto:`) n'est ouvert que si vous cliquez explicitement sur **Signaler l'erreur** ou **Envoyer un avis** (l'e-mail de réponse est également optionnel).

## Missing Features (Parité Multiplateforme)

> Suivi dans [`MISSING_FEATURES.md`](../MISSING_FEATURES.md) — écarts actuels hors Linux Desktop (GTK 4) :
- **Android Natif (`android_kotlin/`) :**
  - Mise à jour silencieuse sans validation finale de l'installateur système restreinte par Android hors Google Play (CoinCalc guide l'autorisation et lance directement l'`.apk`).
  - Sélecteur libre RVBA (`ColorWheel`) : utilise des palettes prédéfinies à fort contraste.
  - Raccourcis clavier physiques (`Ctrl+R`, `Ctrl+G`, `Ctrl+H`, `Ctrl+T`, `Ctrl+0`, `Ctrl+Scroll`) : remplacés sur mobile par les contrôles tactiles et le curseur de zoom.
- **Flutter (`flutter_app/` — iOS, macOS, Windows) :**
  - **iOS :** Le sandbox iOS interdit l'installation directe d'`.ipa` ; CoinCalc affiche un tutoriel guidé (`SideStore`/`AltStore`/`Sideloadly`).
  - **macOS / Windows portable :** Ouvre GitHub Releases pour télécharger le `.dmg` ou `.exe`/`.zip`.
  - Sélecteur libre RVBA et gestes GTK spécifiques au bureau.
- **Linux Natif (`coincalc/` — GTK 4) :** Aucune fonctionnalité manquante (`flatpak update` direct sous Flatpak).

## Fonctionnalités Prévues (Roadmap)

> Les éléments ci-dessous sont des **mises à jour prévues** (non encore implémentées) :
- **v0.6 :** Étendre d'abord la limite jusqu'à **10 devises simultanées**, puis ajouter un **sélecteur 3 modes en haut à gauche du graphique** basculant entre le **mode multi-sources** (verrouillé à 2 devises avec fermeture des colonnes supplémentaires, choix des couleurs sur la même plage ou des plages différentes), le **mode multi-devises** (débloque 2 à 10 devises indexées sur la 1re devise avec couleurs personnalisables issues des drapeaux) et le **mode Mèches / Candlestick (OHLC)** (également verrouillé à 2 devises) ; **affichage partagé automatique 50/50 avec graphiques** sur **iPad/tablettes** (devises à gauche, graphique à droite, inversible et désactivable) et **pliables dépliés (Android Fold et iPhone pliable)** ; ainsi que les **styles visuels Windows** (**Windows 11**, **Windows 7 / Vista Frutiger Aero**).
- **v0.7 :** Interrupteur centré **Change ↔ Ultra Calculatrice** sous la barre principale (avec 3 blocs initiaux devise/montant reliés par des opérateurs mathématiques jusqu'au résultat final, et un sous-interrupteur **« Saisie libre »** acceptant les équations comme `BTC(1) + USD(20)`), accompagné de **Tutoriels interactifs** dans le menu **`?` Aide** pour guider à travers conversions, graphiques, sources, calculatrice et personnalisation.
