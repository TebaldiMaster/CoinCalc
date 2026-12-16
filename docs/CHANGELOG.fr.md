🌐 [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | **Français** | [日本語](CHANGELOG.ja.md)

# Changelog (Français)

## [0.5.0] - 2026-12-16

### Ajouté & Amélioré (Toutes Plateformes : Linux GTK 4, Flutter & Android Kotlin)
- **Périodes à Long Terme (`15`, `20`, `30 ans`) & Plage Personnalisée :** Prise en charge sur Yahoo Finance, Yahoo Crypto, Frankfurter (depuis 1999), BCB PTAX, Bank of Canada et Binance tout en préservant l'affichage graphique avec Wise (périodes non prises en charge grisées et désactivées, Option B).
- **Saisie de Dates Adaptée & Validation Stricte :** Champs avec barres `/` dessinées et calendrier intégré sur ordinateur ; sélecteur natif du système sans saisie manuelle sur Android/iOS. Un message rouge à bordure fine signale immédiatement si `Date de début >= Date de fin`.
- **Changement de Source Graphique Manuel/Auto :** Nouvelle option dans **Général** (**Manuel** par défaut) sondant les sources gratuites et proposant une liste déroulante opaque des sources disponibles.
- **Format Global Date & Heure :** Toutes les dates et heures s'adaptent à la langue ainsi qu'aux options d'**Apparence** (**Format de date** : `Automatique`, `Européen`, `Américain` ; **Format de l'heure** : `Automatique`, `24h`, `12h AM/PM`).
- **Ordre dans Apparence :** **Affichage des devises** déplacé en **1re position** sur toutes les plateformes.

## [0.4.4.1] - 2026-12-15 (Android)

### Corrigé & Amélioré (Android Kotlin Uniquement)
- **Menus Déroulants 100 % Opaques Partout :** Définition de `opaqueSurface` pour `surfaceContainer*` dans le thème Glass et `containerColor` opaque explicite (`tonalElevation = 0.dp`) sur les 9 `DropdownMenu` Android (période du graphique, source et paramètres), tout en préservant la transparence des cartes.
- **Boutons « À propos » Arrondis Style Zorin / Libadwaita :** Refonte des liens de la fenêtre **À propos** (*Site officiel*, *GitHub*, *Flathub*, *Autres plateformes*) en cartes groupées plus légères et arrondies (`16.dp` / `6.dp`) avec un fond distinct du dialogue. *(Linux et iOS restent en `0.4.4` ; Windows et macOS en `0.4.3.2`.)*

## [0.4.4] - 2026-12-15

### Ajouté & Corrigé (Linux GTK 4, Android Kotlin & iOS)
- **Contraste Automatique Adaptatif (Linux GTK 4 & Android) :** Option **Maintenir le contraste automatique** ajoutée dans **Apparence** (activée par défaut) ajustant automatiquement cartes, bordures et lisibilité du texte selon le fond personnalisé.
- **Journal Markdown, Licence non présélectionnée & Menu À propos neutre (Linux GTK 4) :** Le Changelog met en forme titres, listes, **gras**, `code` et liens ; la Licence s'ouvre sans sélectionner le texte et **Autres plateformes** conserve la même palette neutre que les autres options.
- **Pop-up À propos sans plantage (Android) & flèche ↑ Réduire (Android & iOS) :** Fenêtre `AlertDialog` rétablie sur Android via le PNG `R.drawable.ic_launcher_fg` ; icône **Réduire** orientée vers le haut (`↑`) sur Android et iOS *(Windows et macOS restent en `v0.4.3.2`)*.

## [0.4.3.2] - 2026-12-15

### Corrigé & Amélioré (Toutes Plateformes)
- **Libellés plus explicites en PT-BR & ES (GTK 4, Flutter & Android) :** Distinction claire entre source de cotation et couleur de police (libellé français conservé).
- **Couleurs dynamiques texte/icônes & Paramètres 100 % opaques :** `LocalContentColor` corrigé sur Android pour que la flèche d'inversion (`⇄`), *« Avec taxe (Wise) »* et les icônes respectent la couleur du thème/police (ainsi que `iconTheme`/`onSurface` sous Flutter) ; opacité à **100 %** sur les Paramètres Android.
- **Recalcul fiable au clic sur Inversion (`⇄`) :** Correction de `getPairRate()` et du swap sur Android et Flutter (valeur du haut conservée, valeur inférieure et frais Wise recalculés aussitôt ; GTK 4 rafraîchit aussi le graphique en Mode Avancé).
- **Clavier calculatrice rétractable (Android & Flutter) :** Bouton **Réduire** ajouté sous le pavé et fermeture en touchant l'arrière-plan.
- **Page À propos dédiée dans l'application (Android & Flutter) :** Remplacement de la fenêtre modale par une page interne avec flèche retour (`←`).
- **Vérification de mises à jour résiliente :** Secours par redirection web GitHub contre les limites d'API et notification claire affichant le numéro de version lorsque l'app est déjà à jour.

## [0.4.3.1] - 2026-12-15

### Ajouté & Amélioré
- **Site Officiel & Menu Déroulant « Autres plateformes » dans À propos (GTK 4, Flutter & Android Kotlin) :** Lien vers le **Site officiel** ajouté au-dessus de GitHub et remplacement de `Mobile` par un menu rétractable listant dynamiquement uniquement les plateformes autres que celle exécutée (`Linux`, `Android`, `iOS`, `macOS`, `Windows`).
- **Marge & Redimensionnement Dynamique GTK 4 :** Marge inférieure élargie et ajustement automatique de la hauteur à l'ouverture/fermeture du menu **Autres plateformes**.

## [0.4.3] - 2026-12-15

### Ajouté
- **Icône Unifiée sur Toutes les Plateformes :** L'icône du bureau ([`assets/coincalc.svg`](../assets/coincalc.svg)) équipe désormais **Android Kotlin**, **Flutter** (iOS, macOS, Windows) et **Windows GTK 4**.
- **Parité Android Kotlin & Thème Glassmorphism :** Nouveau thème **Glass** par défaut (inspiré de Semifusa Android Player), paramètres par onglets (**Général**, **Apparence**, **Aide**), **Mode Avancé avec graphiques `Canvas` interactifs**, 28 devises fiduciaires, 13 cryptos, recherche, cache hors ligne et toutes les sources.
- **Saisie Mobile & Bordures Visibles :** Option mobile dans **Apparence** (**Calculatrice interne par défaut** bloquant le clavier système sous le champ actif vs **Clavier numérique avec symboles**) ; boutons de devise avec bordure visible.
- **Format `Code — Nom`, Couleur d'Arrière-Plan & Flux de Mise à Jour :** Format par défaut **Code — Nom**, **Couleur d'arrière-plan** personnalisable, pop-up de mise à jour, résumé en 1 phrase dans Paramètres, récupération d'échec, guide d'autorisation APK Android et tutoriel iOS.

### Modifié & Sécurité
- **Bouton `+` Fiduciaire Uniquement :** N'ajoute jamais de crypto automatiquement et remplace les devises non calculables.
- **Durcissement OWASP & CI :** Journaux privés `0o600`, validation stricte `#RRGGBB`, limites AST, HTTPS + plafond 2 Mo, nettoyage CRLF, Android R8/`allowBackup=false`/`usesCleartextTraffic=false`, historiques complets Flutter et tentatives de téléversement CI.

## [0.4.2] - 2026-12-14

### Corrigé
- **Graphiques Historiques Crypto (CoinGecko, Binance, Kraken, Yahoo Crypto) :** Correction des paires Fiduciaire → Crypto par inversion automatique, ajout de l'historique OHLC **Kraken**, support des paires hors USD sur **Yahoo Crypto** et basculement automatique d'historique.
- **Cohérence des Périodes & Retour Automatique au Mode Simple (`chart.py`, `window.py`, Flutter) :** Le menu des périodes reflète de façon cohérente la disponibilité réelle de la source active ; passer de Crypto → Fiduciaire en créant une paire identique (`USD/USD`) en mode Avancé replie automatiquement vers le mode Simple sans erreur.
- **Erreurs Différenciées (`CC-HIST-002`), Fenêtre/Mémoire, Wise & Périodes `1h`/`24h` :** Boucle de mise en page GTK 4 éliminée lors du retour au mode Simple avec des cryptos ; correction du basculement automatique depuis **Wise** sur les petits montants et restauration de la ligne dédiée frais/taxe (**montant déduit + pourcentage**) ; ajout de **Heure (1h)**, correction de **Jour (24h)** sur 24 heures réelles et vérification visuelle Xvfb (`coincalc-verify` + liste de contrôle interne).

## [0.4.1] - 2026-12-14

### Ajouté
- **Application Android Native (Kotlin + Jetpack Compose / Material You) (`android_kotlin/`) :** Material 3 avec couleurs dynamiques, pilule de source groupée, 2–4 devises, échelles, calculatrice et signalement d'erreurs.
- **Basculement Automatique de Source (`auto_fallback_source`) :** Activé par défaut ; bascule vers une source compatible si une devise n'est pas prise en charge (désactivable dans **Général**).
- **Lecteur de Changelog & Menu Aide Unifié (`Paramètres → Aide`) :** **Changelog** dans les 6 langues, **À propos** cliquable ouvrant une fenêtre dédiée et toutes les options regroupées (Linux GTK 4, Flutter et Android Kotlin).
- **Options de Mise à Jour Séparées :** **Vérifier les mises à jour automatiquement** séparé de **Mettre à jour automatiquement** (grisé si la vérification auto est désactivée).
- **Pilule de Source Intuitive :** Sélecteur `[Fiduciaire | Crypto]` regroupé avec le menu de la source active.

### Corrigé
- **Changement de Devise (Fiduciaire ↔ Crypto) :** Réinitialise les anciennes échelles, synchronise l'affichage, recalcule aussitôt et ouvre une fenêtre d'erreur (`CC-SRC-003` / `CC-NET-001`) en cas d'impossibilité.

## [0.4.0] - 2026-12-14

### Ajouté
- **13 Cryptomonnaies & Stablecoins :** `BTC`, `ETH`, `SOL`, `BNB`, `XRP`, `ADA`, `LTC`, `LINK`, `USDT`, `USDC`, `DAI`, `EURC` + **Pearl (`PEARL`)**, avec **CoinGecko**, **Binance**, **Kraken** et **Yahoo Finance (Crypto)** exécutés simultanément avec les sources fiduciaires.
- **Échelles de Sous-unités :** `BTC / mBTC / sat`, `ETH / mETH / Gwei`, `SOL / mSOL / lamport`, `LTC / mLTC / litoshi`.
- **Zoom & Mise à l'échelle Dynamique :** `Ctrl + Scroll`, `Ctrl+0`, pourcentage dans **Apparence**, adaptation à la taille de fenêtre et résultat mathématique ~4–5 pt plus grand.

## [0.3.1] - 2026-12-14

### Ajouté
- **Banco Central do Brasil (PTAX)** et **Bank of Canada** ; lien discret sur **Tebaldi** vers GitHub et section de liens (*bientôt disponible*).

### Corrigé
- **Wise « Avec frais/taxes » :** Conserve toujours le 1er bloc comme référence fixe.

## [0.3.0] - 2026-12-14

### Ajouté
- **Application Multiplateforme Flutter (`flutter_app/`) :** Material 3 pour **Android**, **iOS** et **Windows** (2–4 devises, 6 sources, calculatrice, graphiques `fl_chart`, 6 langues, signalement d'erreurs).
- **Licence MIT, Confidentialité & Documentation :** Affichage de `LICENSE` dans **Aide → Licence** sur toutes les versions, README/Changelogs en 6 langues et note de confidentialité.
- **GitHub Actions :** Workflows `build-windows.yml` et `build-flutter.yml` (Android APK, Windows, iOS).

## [0.2.0] - 2026-12-14

### Ajouté
- **Signalement d'erreurs & Diagnostic :** Codes d'erreur (`CC-NET-001`, etc.), bouton **Signaler l'erreur** avec champ e-mail de réponse optionnel et génération `mailto:36236888+TebaldiMaster@users.noreply.github.com` incluant le journal de session.
- **Journaux de session & persistants :** Journal temporaire (`/tmp/coincalc-session.log`) et option **Enregistrer les journaux après fermeture** (`persist_logs`, désactivée par défaut) dans **Paramètres → Général**.
- **Avis & Mises à jour dans Aide :** Formulaire **Envoyer un avis**, bouton **Vérifier les mises à jour** (`updater.py` prêt pour GitHub/APT/Flathub) et option **Mettre à jour automatiquement** dans **Général**.
- **Traductions & Tests :** Traductions dans les 6 langues et tests unitaires.

## [0.1.0] - 2026-12-14

### Ajouté
- Interface native **GTK 4 + Libadwaita**, cache hors ligne, 2 à 4 devises simultanées (`+`, `×`, `⇄`), édition bidirectionnelle et recherche de devises.
- Sources : **Wise** (avec option **Avec frais/taxes**), **Yahoo Finance**, **AwesomeAPI**, **Frankfurter (BCE)**, **Banco Central (PTAX)** et **Open ExchangeRate-API**.
- Calculatrice intégrée (`Ctrl+T`), modes Simple/Avancé (`Ctrl+M`) avec graphiques **Cairo**, 2–10 décimales, thèmes/couleurs personnalisables, 6 langues et raccourcis `.desktop`.
