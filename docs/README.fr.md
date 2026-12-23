<div align="center">

🌐 [English](../README.md) | [Português (Brasil)](README.pt-BR.md) | [Español](README.es.md) | [Deutsch](README.de.md) | **Français** | [日本語](README.ja.md)

<sub>Changelog: [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)</sub>

# CoinCalc

**Calculatrice de devises avec graphiques de change pour Linux, Android, Windows, macOS et iOS.**

[![Version](https://img.shields.io/badge/version-0.5.3-blue.svg)](CHANGELOG.fr.md)
[![Licence : MIT](https://img.shields.io/badge/Licence-MIT-green.svg)](../LICENSE)
[![Python](https://img.shields.io/badge/Python-3.10%2B-3776AB.svg)](https://www.python.org/)
[![GTK4](https://img.shields.io/badge/GTK-4-4A86CF.svg)](https://gtk.org/)
[![Libadwaita](https://img.shields.io/badge/Libadwaita-1.5%2B-3584E4.svg)](https://gnome.pages.gitlab.gnome.org/libadwaita/)

</div>

---

## Objectif

**CoinCalc** s'intègre naturellement à Zorin OS et GNOME pour offrir des conversions rapides et précises, l'estimation des frais **Wise** et l'analyse graphique des taux historiques.

## Avertissements (Warnings)

> Limitations non implémentables imposées par les systèmes d'exploitation ([`WARNINGS.md`](../WARNINGS.md)) :
- **Android (`.apk`) :** Hors Google Play, Android bloque le remplacement silencieux de l'APK sans confirmation système ; CoinCalc guide vers l'autorisation et lance directement l'installateur `.apk`.
- **iOS (`.ipa` Sideload) :** Le sandbox Apple interdit l'installation programmatique d'`.ipa` hors App Store ; CoinCalc affiche un tutoriel guidé (`AltStore` / `SideStore` / `Sideloadly`, renouvellement tous les 7 jours).
- **macOS (`.dmg`) & Windows Portable (`.zip`) :** Ouvre GitHub Releases plutôt qu'un remplacement silencieux (`flatpak update` sous Linux Flatpak). Au premier lancement sur macOS, autorisez l’app dans **Réglages Système → Confidentialité et sécurité → Ouvrir quand même**.

## Canaux de distribution

Les versions stables sont recommandées au quotidien. Les versions expérimentales portent la mention « Pre-release » sur GitHub et peuvent contenir des erreurs. Le canal est défini séparément pour chaque plateforme.

| Plateforme | Stable | Expérimental |
| --- | --- | --- |
| Linux | [linux-v0.4.4](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.4.4) | [linux-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.5.2.1-r1) |
| Android | [android-v0.4.4.1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.4.4.1) | [android-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.5.2.1-r1) |
| Windows | [v0.4.3.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.4.3.2) | [windows-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/windows-v0.5.2.1-r1) |
| macOS | [v0.4.3.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.4.3.2) | [macos-v0.5.2.1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/macos-v0.5.2.1) |
| iOS | [ios-v0.4.4](https://github.com/TebaldiMaster/CoinCalc/releases/tag/ios-v0.4.4) | [v0.5.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.5.2) |

Le tableau inclut des paquets historiques. Les paquets pour macOS et iOS sont distribués en `.dmg` et `.ipa`, sans la signature de développeur Apple payante. Les pages des versions indiquent les étapes d’installation et les sommes de contrôle SHA-256.

Le noyau partagé en Rust expose l’ABI C versionnée 1.2. Linux utilise GTK et Python, Android Jetpack Compose et Kotlin. Windows, macOS et iOS utilisent Flutter et Dart. La v0.5.3 ajoute les modes Change et Payer, avec un catalogue des tarifs de cartes. [Politique de confidentialité](privacy.fr.md). [Branches de développement et structure du dépôt](../docs/repository-layout.md).

## Fonctionnalités

- **Convertisseur Multi-Devises (2 à 4 Colonnes) :** Jusqu'à 4 devises simultanées (`+` / `×`), édition bidirectionnelle, inversion adjacente (`⇄`) et sauvegarde des dernières devises.
- **Sources Simultanées (Fiduciaire + Crypto) :** **Wise** (avec frais/taxes), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (BCE)**, **Banco Central do Brasil (PTAX)**, **Bank of Canada**, **Open ExchangeRate-API** + **CoinGecko**, **Binance**, **Kraken** et **Yahoo Finance (Crypto)** pour 12 cryptos/stablecoins + **Pearl (`PEARL`)**, avec échelles (`sat`, `Gwei`, `lamport`, `litoshi`) et basculement automatique de source.
- **Zoom & Mise à l'échelle Dynamique :** `Ctrl + Scroll`, `Ctrl+0`, pourcentage dans Apparence et adaptation à la fenêtre.
- **Calculatrice Intégrée & 3 Actions de Copie :** Expressions mathématiques (`150 + 45`, `200 * 1.15`, `%`), icône intégrée au champ actif sur ordinateur (**Manuel** / **Automatique**), bouton **`Réduire ↑`** et copie du **Résultat**, de la **Formule (`𝑓𝑥`)** ou du **Résumé + Source** (avec toast mobile).
- **Modes Simple & Graphiques (`Ctrl+G`) & Aide Modale (`?` / `Ctrl+H`) :** Graphique **Cairo** (**1h**–**30a**, **Personnalisé**) avec **cascade Manuelle/Auto**, **synchronisation séparée de source**, **10 couleurs dans la carte**, Min, Max, Variation (`%`) et infobulle au survol.
- **Personnalisation (`Ctrl+,` / `Ctrl+S`) :** 2 à 10 décimales, thème **Glass** (Android)/Système/Clair/Sombre, **sélecteur libre RVB/TSV** multiplateforme, **Contraste automatique (`WCAG >= 4.2:1`)**, **Raccourci Bureau**, **Format de date et d'heure**, format **`Code — Nom`**, Changelog 6 langues et mises à jour guidées.
- **Diagnostic & Avis :** Catalogue unifié [`ERRORS_GUIDE.md`](../ERRORS_GUIDE.md) (`CC-*`), rapport post-plantage au redémarrage, suppression auto après 7 jours et envoi **Formspree** + **GitHub Issues**.

## Technologies Utilisées

- **Python 3, GTK 4 & Libadwaita + Pango (`PyGObject`), Cairo (`pycairo`), CSS & SVG :** Édition native Linux, raccourcis bureau et Windows GTK 4 (`PyInstaller`).
- **Dart & Flutter (`flutter/`) :** Builds **Material You (Material 3)** pour **Windows**, **iOS** et **macOS** (`fl_chart`, `http`, `shared_preferences`, `url_launcher`).
- **Kotlin & Jetpack Compose (`platforms/android/`) :** Application Android native avec thème **Glassmorphism**, graphiques `Canvas`, raccourcis clavier physiques, `FileProvider` et R8/ProGuard (`Gradle`).
- **HTML5, CSS3 & JavaScript (`site/`) :** Site officiel sur GitHub Pages avec API directe **Formspree**.
- **Empaquetage & CI/CD :** `.deb`, `.flatpak`, **Inno Setup** (`.exe`), `.ipa`, `.dmg` (`/Applications` symlink), SVG/PNG/ICO et **GitHub Actions**.

## Compatibilité & Configuration Requise

| Plateforme | OS et Version Supportés | Architecture | Formats, Code & Interface | Dépendances & Sécurité | Espace Disque & Hors Ligne |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Linux** | Zorin OS 18+, Ubuntu, Debian, Fedora, Arch (X11 / Wayland) | `x86_64` | `.deb`, `.flatpak`, `.tar.gz` portable, source (`platforms/linux/coincalc/` — **GTK 4 + Libadwaita**, Cairo, icône unifiée) | `.flatpak` : runtime GNOME Platform 50 inclus ; `.deb`/source : Python 3.10+, GTK 4, Libadwaita 1.5+, PyGObject, `pycairo` · Durcissement OWASP (`0o600`, AST/`#RRGGBB`) | ~25 Mo · Cache hors ligne complet (`rates_cache.json`) |
| **Windows** | Windows 10 / 11 (64 bits) | `x86_64` | Installateur (`-setup.exe`) & Portable (`.zip`) (`flutter/`), icône unifiée | Aucune (moteur Flutter inclus ; installation sans droits admin ; garde HTTPS OWASP) | ~30 Mo · Cache hors ligne |
| **Android** | Android 7.0 Nougat – Android 15 (API 24–35) | ARM64 / ARMv7 / x86_64 | `.apk` signé (`platforms/android/` — **Kotlin + Jetpack Compose Glassmorphism**, graphiques `Canvas`, icône unifiée) | Aucune (zéro télémétrie et sans Google Play Services ; permissions minimales : Internet + installation ; R8, `allowBackup=false`) | ~10 Mo · Cache hors ligne local |
| **iOS** | iOS 15+ (iPhone & iPad) | 64 bits (`arm64`) | `.ipa` non signé par **Sideload** (`flutter/` — **Flutter Material 3**, icône unifiée) | **AltStore**, **SideStore** ou **Sideloadly** (Apple ID gratuit, renouvellement tous les 7 jours ; `ITSAppUsesNonExemptEncryption = false`) | ~20 Mo · Cache hors ligne local |
| **macOS** | macOS 12+ (Apple Silicon & Intel) | `arm64` (M1–M4) & `x86_64` | `.dmg` signé ad-hoc (`flutter/` — **Flutter Material 3**, icône unifiée) | Aucune (moteur Flutter inclus ; autoriser dans Confidentialité et sécurité au 1er lancement) | ~45 Mo · Cache hors ligne local |

## Installation sur Toutes les Plateformes

> Téléchargez les paquets depuis le [**Site Officiel**](https://tebaldimaster.github.io/CoinCalc/#downloads) ou les [**GitHub Releases**](https://github.com/TebaldiMaster/CoinCalc/releases).

### 1. Linux (`.deb` / `.flatpak` / `.tar.gz` / Sources)
- **Ubuntu / Zorin OS / Debian (`.deb`) :** `sudo apt install ./CoinCalc-linux-0.5.3-amd64.deb`
- **Flatpak :** téléchargez `CoinCalc-linux-0.5.3-x86_64.flatpak` puis `flatpak install ./CoinCalc-linux-0.5.3-x86_64.flatpak` *(publication officielle sur **Flathub** prévue en `v0.6`)*.
- **Portable (`.tar.gz`) :** `tar -xzf CoinCalc-linux-0.5.3-x86_64.tar.gz && python3 CoinCalc-linux/main.py`
- **Depuis les Sources :**
  1. **Installer les dépendances :**
     - Ubuntu/Debian/Zorin : `sudo apt install -y git python3 python3-gi python3-gi-cairo gir1.2-gtk-4.0 gir1.2-adw-1`
     - Fedora : `sudo dnf install -y git python3 python3-gobject python3-cairo gtk4 libadwaita`
     - Arch : `sudo pacman -S --needed git python python-gobject python-cairo gtk4 libadwaita`
  2. **Installer Rust** depuis [rustup.rs](https://rustup.rs) et un compilateur C (`gcc`). Ils compilent le noyau partagé.
  3. **Cloner, compiler le noyau et exécuter :**
     ```bash
     git clone https://github.com/TebaldiMaster/CoinCalc.git ~/.CoinCalc
     cd ~/.CoinCalc
     cargo build --release --locked --manifest-path core/Cargo.toml
     python3 main.py
     ```

### 2. Windows (`-setup.exe` / `.zip` Portable)
1. Téléchargez **`CoinCalc-Windows-0.5.3-x64-setup.exe`** ou la version portable **`CoinCalc-Windows-0.5.3-x64.zip`**.
2. Lancez l'installateur (aucun privilège admin requis) ou extrayez le `.zip` et ouvrez `CoinCalc.exe`. Si SmartScreen bloque : **Informations complémentaires** → **Exécuter quand même**.

### 3. Android (`.apk`)
1. Téléchargez **`CoinCalc-android-0.5.3.apk`** sur votre appareil et appuyez dessus.
2. Lors de la 1re installation, autorisez les sources inconnues dans **Paramètres** pour votre navigateur/gestionnaire de fichiers.

### 4. iOS (`CoinCalc-iOS-0.5.3.ipa` Sideload)
1. Il vous faut un ordinateur, un câble, un compte Apple (un compte gratuit suffit) et iOS 15 ou version ultérieure. Téléchargez **`CoinCalc-iOS-0.5.3.ipa`** sur l’ordinateur.
2. Installez Sideloadly sur Windows ou Mac. Sous Windows, installez aussi iTunes et iCloud depuis le site d’Apple, et non depuis le Microsoft Store. Connectez l’iPhone ou l’iPad, faites glisser **`CoinCalc-iOS-0.5.3.ipa`** dans Sideloadly, saisissez votre compte Apple et lancez l’installation.
3. Sous iOS 16 ou version ultérieure, ouvrez Réglages → Confidentialité et sécurité → Mode développeur, en bas de la liste, activez-le et redémarrez l’appareil.
4. Ouvrez Réglages → Général → VPN et gestion de l’appareil, touchez votre compte Apple, puis Faire confiance. Ouvrez ensuite CoinCalc.
5. Avec un compte gratuit, l’app ne s’ouvre plus après 7 jours et la limite est de 3 apps installées ainsi. Pour renouveler, répétez l’étape 2 avec le même compte, sans supprimer l’app. AltStore Classic et SideStore sont des alternatives qui renouvellent les apps en arrière-plan.

Aide officielle : [Sideloadly](https://sideloadly.io/) · [AltStore Classic](https://faq.altstore.io/) · [SideStore](https://docs.sidestore.io/)

### 5. macOS (`.dmg`)
1. Nécessite macOS 12 ou version ultérieure. Téléchargez et ouvrez **`CoinCalc-macOS-0.5.3.dmg`**, puis glissez CoinCalc dans Applications.
2. Ouvrez CoinCalc. macOS affiche un avertissement, car l’app n’a pas le certificat Apple payant. Fermez l’avertissement sans placer l’app dans la corbeille.
3. Ouvrez Réglages Système → Confidentialité et sécurité, faites défiler jusqu’à Sécurité et cliquez sur Ouvrir quand même. Le bouton reste disponible environ une heure. Confirmez avec votre mot de passe. Cela n’est nécessaire qu’à la première ouverture de chaque version.
4. Si macOS indique que l’app est endommagée ou si le bouton n’apparaît pas, téléchargez de nouveau le fichier depuis la page de la version. Si le problème persiste, exécutez dans le Terminal :
   ```bash
   xattr -dr com.apple.quarantine /Applications/coincalc.app
   ```

Aide officielle : [Apple](https://support.apple.com/102445)

## Raccourcis Clavier

| Raccourci | Action |
| :--- | :--- |
| `Ctrl+R` | Actualiser les taux |
| `Ctrl+G` | Basculer Simple / Graphiques |
| `Ctrl+H` | Fenêtre modale d'Aide (Raccourcis) |
| `Ctrl + Scroll` / `Ctrl+0` | Zoom (+ / - / 100%) |
| `Ctrl+,` / `Ctrl+S` | Ouvrir les Paramètres |

## Commentaires & Signalement de Bugs

Vos retours sont précieux ! [Ouvrez une *issue* sur GitHub](https://github.com/TebaldiMaster/CoinCalc/issues/new) ([voir les issues](https://github.com/TebaldiMaster/CoinCalc/issues)), envoyez un message direct via **Formspree** sur [tebaldimaster.github.io/CoinCalc](https://tebaldimaster.github.io/CoinCalc/) ou dans l'app **Paramètres → Aide → Envoyer un avis** / **Envoyer le rapport** (`ERRORS_GUIDE.md`).

## Confidentialité

**CoinCalc** ne collecte aucune télémétrie automatique ni donnée personnelle en arrière-plan.
Les **seules** données transmises concernent explicitement vos **avis ou rapports d'erreurs/plantages** (`Formspree` POST ou **GitHub Issue** optionnelle) — rien n'est envoyé sans votre accord. L'e-mail de réponse est facultatif et les journaux expirent par défaut après **7 jours**.

## Missing Features (Parité Multiplateforme)

> Suivi dans [`MISSING_FEATURES.md`](../MISSING_FEATURES.md) (restrictions système non implémentables dans [`WARNINGS.md`](../WARNINGS.md)) :

Aucune fonctionnalité manquante.

## Fonctionnalités Prévues (Roadmap)

> Les éléments ci-dessous sont des **mises à jour prévues** (non encore implémentées) :
- **v0.6 :** Étendre d'abord la limite jusqu'à **10 devises simultanées**, puis ajouter un **sélecteur 3 modes en haut à gauche du graphique** basculant entre le **mode multi-sources** (verrouillé à 2 devises avec fermeture des colonnes supplémentaires, choix des couleurs sur la même plage ou des plages différentes), le **mode multi-devises** (débloque 2 à 10 devises indexées sur la 1re devise avec couleurs personnalisables issues des drapeaux) et le **mode Mèches / Candlestick (OHLC)** (également verrouillé à 2 devises) ; **affichage partagé automatique 50/50 avec graphiques** sur **iPad/tablettes** (devises à gauche, graphique à droite, inversible et désactivable) et **pliables dépliés (Android Fold et iPhone pliable)** ; **styles visuels Windows** (**Windows 11**, **Windows 7 / Vista Frutiger Aero**) ; et **soumission officielle sur Flathub** (`com.tebaldi.CoinCalc`).
- **v0.7 :** Interrupteur centré **Change ↔ Ultra Calculatrice** sous la barre principale (avec 3 blocs initiaux devise/montant reliés par des opérateurs mathématiques jusqu'au résultat final, et un sous-interrupteur **« Saisie libre »** acceptant les équations comme `BTC(1) + USD(20)`), accompagné de **Tutoriels interactifs ajoutés dans la section d'Aide (`?`) existante** (contenant actuellement les Raccourcis) pour guider à travers conversions, graphiques, sources, calculatrice et personnalisation.
