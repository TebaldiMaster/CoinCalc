🌐 [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | **Français** | [日本語](CHANGELOG.ja.md)

# Changelog (Français)

Toutes les modifications notables de **CoinCalc** sont documentées dans ce fichier.

Le format s'appuie sur [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
et ce projet respecte [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## Avertissements (Warnings)

> Limitations non implémentables liées aux systèmes d'exploitation, suivies dans `WARNINGS.md` :
- **Android (`.apk`) :** Hors Google Play, Android bloque le remplacement silencieux de l'APK sans confirmation système ; à la 1re mise à jour, CoinCalc guide vers l'autorisation requise et lance directement l'installateur `.apk`.
- **iOS (`.ipa` Sideload) :** Le sandbox Apple interdit l'installation programmatique d'`.ipa` hors App Store ; CoinCalc affiche un tutoriel guidé (`AltStore` / `SideStore` / `Sideloadly`, renouvellement tous les 7 jours pour comptes gratuits) vers GitHub Releases.
- **macOS (`.dmg`) & Windows Portable (`.zip`) :** Ouvre GitHub Releases plutôt qu'un remplacement silencieux (`flatpak update` sous Linux Flatpak). Au premier lancement sur macOS, autorisez l’app dans **Réglages Système → Confidentialité et sécurité → Ouvrir quand même**.

## [0.5.3] - Non publiée

### Nouveautés

- **Modes Change et Payer :** Payer estime un achat à l’étranger avec la carte choisie pour chaque devise. Le **?** du total détaille le cours, la majoration de l’émetteur, les taxes, les avantages, les sources, les dates et ce qui manque.
- **Date de l’achat :** dans Payer, indiquez quand l’achat a été fait. L’application utilise le cours, le tarif et les taxes enregistrés pour ce jour, affiche la date du cours et demande votre propre cours en l’absence d’historique. La date revient à aujourd’hui à la fermeture de l’application.
- **Catalogue des tarifs de cartes :** il couvre 62 marchés et 38 devises, est inclus dans l’application et fonctionne hors ligne. Si un tarif est inconnu, l’application affiche un sous-total et accepte vos propres valeurs.
- **Préférences de mise à jour :** choisissez quand actualiser les cours et les tarifs, pour toutes les cartes, une devise ou une seule carte. Vous pouvez vérifier, annuler et restaurer une copie antérieure du catalogue.
- **Téléchargement du catalogue :** choisissez entre les seuls changements (par défaut), les seules devises utilisées ou le catalogue complet.
- **Confidentialité avec Wise :** le montant saisi n’est envoyé à Wise qu’en mode Change avec **Avec frais/taxes** activé. Vous pouvez demander une confirmation avant l’envoi ou ne jamais l’envoyer.
- **Politique de confidentialité** dans l’application, sous la licence, en six langues.

### Améliorations et corrections

- Wise n’est plus utilisé comme source de secours automatique.
- Les frais Wise n’affichent que les taxes que Wise déclare prélever et incluent la taxe absente de son cours pour AED, INR, MXN et PHP.
- Lorsqu’une source échoue, l’application indique laquelle et pourquoi, et propose de réessayer, d’utiliser les dernières données valides ou de continuer hors ligne.
- **Aide** en trois blocs : navigation, mises à jour et diagnostic (auparavant dans Général) et informations sur l'application. Le **?** de l'écran principal ouvre aussi **À propos**.
- Quand une colonne repasse de crypto à fiduciaire et que l'USD est déjà utilisé, l'application choisit au hasard une autre devise libre au lieu de répéter l'USD.
- **Linux, Windows, iOS et macOS :** une deuxième colonne passée en crypto reçoit une autre cryptomonnaie au lieu de répéter le BTC.
- Le bouton **fx** copie la formule avec le résultat et le code de la devise, par exemple `10+5 USD = 15 USD`. Dans Général, au comportement de l'application, vous pouvez choisir le code des deux côtés, dans chaque terme ou la formule seule.
- **Android, iOS et macOS :** **Mettre à jour automatiquement** est grisé jusqu'à ce que l'application soit dans les boutiques officielles. La vérification des mises à jour fonctionne toujours, manuellement et au démarrage.
- **Aide de Payer et de Wise :** chaque coût indique désormais le montant sur lequel il s’applique, et l’aide additionne les éléments jusqu’au total. Les taxes indiquent leur source, leur date d’entrée en vigueur et la date de vérification. Lorsque CoinCalc ajoute une taxe aux frais de Wise, les frais et la taxe apparaissent séparément.
- **Payer :** la ligne sous le montant n'affiche plus que les parties du total, chacune avec un sigle, comme **CRS**, **MAJ** et **IOF**. Leur signification, le taux, sa source, sa date et les avis sont dans le **?** de la devise.
- **Petits montants en crypto :** quand le montant est inférieur aux décimales choisies, l'unité passe à la plus petite, comme **sat** pour le Bitcoin. Votre unité revient dès que le montant le permet. Cette option se désactive dans le comportement de l'application, dans les paramètres.
- **Android, Windows, iOS et macOS :** les dix devises fiduciaires que seul Linux proposait sont maintenant disponibles : CZK, HUF, ILS, AED, SAR, TWD, THB, IDR, MYR et PHP. Toutes les applications ont les mêmes 38.
- **Noms des devises :** ils s’affichent maintenant en espagnol, allemand, français et japonais, et la recherche les trouve.
- **Windows et macOS :** les touches de la calculatrice gardent leur hauteur dans les fenêtres larges, et le clavier entier tient à l’écran.
- **Windows, macOS et iOS :** les devises ont leur drapeau sous Windows, et les cartes de devise ont la même apparence que sous Linux et Android.
- **Windows :** la zone du portefeuille (source du taux et type d'opération) a maintenant la même apparence que sous Linux et Android.
- **Linux (Flatpak) :** le raccourci sur le bureau est maintenant réellement créé. Pour cela, le paquet peut accéder au dossier du bureau.
- **Android :** les montants ne deviennent plus vides lorsque vous ajoutez ou retirez une devise.
- **Android et iOS :** à l’ouverture du graphique, l’écran défile maintenant jusqu’à lui, en portrait comme en paysage.
- **Windows :** l'application inclut désormais les bibliothèques Visual C++ et les certificats racine dont elle a besoin. Sur un Windows fraîchement installé, elle ne s'ouvrait pas ou s'ouvrait sans mettre à jour les tarifs des cartes.
- **Windows :** la barre des sources et les cases de devise ne sont plus coupées dans les fenêtres de largeur moyenne.
- **Linux :** l'application reconnaît un raccourci CoinCalc sur le bureau quelle que soit sa graphie, comme **COIN calc** ou **coin_calc**, et masque le bouton de création.
- Le calcul de toutes les plateformes est effectué par le noyau Rust partagé (ABI C 1.2).

## [0.5.2.1] - 2026-12-18

### Migration technique

- Le noyau partagé en Rust expose l’ABI C versionnée 1.1. Linux utilise GTK et Python, Android Jetpack Compose et Kotlin. Windows, macOS et iOS utilisent Flutter et Dart. Les commandes de change et de paiement sont prévues pour la v0.5.3.
- La recherche de mises à jour filtre selon le système, le canal et la compatibilité du paquet. Par défaut, elle recherche les versions stables. Les notes ouvrent un formulaire prérempli avec la plateforme, la version, la révision et le commit du paquet.
- La distribution officielle de la v0.5.2.1 pour macOS et iOS est en attente. Pour la v0.5.2.1, les pages des versions indiquent les étapes d’installation et les sommes de contrôle SHA-256. [Linux](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.5.2.1-r1) · [Android](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.5.2.1-r1) · [Windows](https://github.com/TebaldiMaster/CoinCalc/releases/tag/windows-v0.5.2.1-r1).

## [0.5.2] - 2026-12-16

### Fonctionnalités Implémentées
- **Toutes les Plateformes :**
  - **Taxes Locales Dynamiques Wise & Double Déduction en Direct :** Sigles adaptés à la paire (`IOF`, `GST / TCS`, `BSMV`, `Frais/taxe Wise`), double déduction mise à jour automatiquement lors de la saisie ou inversion (`⇄`), retour à la ligne dynamique et bouton **`?`** explicatif.
  - **3 Actions de Copie par Carte (Résultat, Formule `𝑓𝑥`, Résumé + Source) :** Bouton **`𝑓𝑥` Copier la formule** aux côtés de **Copier le résultat** et **Copier résumé + source**, avec messages toast sur mobile.
  - **Sélecteur 10 Couleurs du Graphique dans la Carte :** Menu opaque **Personnaliser la couleur** dans la 2e carte (visible uniquement en mode Graphiques) avec 10 couleurs distinctes sans doublon, indépendant de la couleur d'accentuation globale.
  - **Synchronisation Source Graphique & Cascade Automatique :** Passage au menu **Manuel / Automatique**, invite initiale pour **Synchroniser la source des graphiques avec les taux**, déblocage de l'union des périodes en mode Automatique et sélecteur **Source du graphique** en bas du panneau.
  - **Fenêtre Modale d'Aide `?` & Grisement des Devises Déjà Ouvertes :** **`?`** ouvre un dialogue modal avec section repliable **Raccourcis** ; les devises déjà sélectionnées sont grisées dans les autres listes.
  - **Suppression Auto des Journaux après 7 Jours & Envoi Formspree Direct :** Interrupteur dépendant **Supprimer les journaux après 7 jours** (actif par défaut) et migration complète de `mailto:` vers Formspree (`https://formspree.io/f/xbgykaap`).
- **Ordinateur (Desktop) :**
  - **Linux (GTK 4) :** Invite au 1er lancement pour **raccourci sur le bureau**, icône dynamique d'en-tête et option d'affichage dans Apparence (`desktop_shortcut.py`).
  - **Windows (GTK 4 & Flutter) :** Détection et bouton dynamique de création de `.lnk` sur le Bureau, tout en conservant l'option dans l'installateur `.exe`.
  - **macOS (Flutter) :** Gestion du raccourci `~/Desktop/CoinCalc.app` et lien symbolique `/Applications` dans le `.dmg`.
- **Mobile :**
  - **Tout Mobile :** **Grille appairée 2 colonnes** en mode paysage, défilement fluide automatique vers le graphique à l'ouverture et bouton compact **`Sources`** sur les écrans portrait étroits.
  - **Android (Kotlin) :** Parité complète avec **sélecteur libre RVB/TSV** + contraste WCAG automatique, **raccourcis clavier physiques** (`Ctrl+R`, `Ctrl+G`, `Ctrl+H`, `Ctrl+0`, `Ctrl+S`/`Ctrl+,`, `Ctrl++`/`Ctrl+-`) et **rapport après plantage** au redémarrage (`CC-CRASH-001`).
  - **iOS (Flutter) :** **Sélecteur libre RVB/TSV** avec contraste automatique et capture globale des plantages.

### Améliorations & UX
- **Toutes les Plateformes :**
  - Fenêtre de mise à jour avec **liens cliquables**, bouton **Voir tout** repliable et barre adaptative (sans `Warnings`) ; **Voir les changements** filtré aux versions manquées ; max. 4 puces courtes dans Paramètres ; libellé clarifié en PT-BR et ES.
  - Déblocage correct des périodes disponibles en mode automatique de graphique.

### Corrections de Bugs
- **Toutes les Plateformes :**
  - Corrigés le recalcul Wise après inversion `⇄`, la séparation couleur d'accent/graphique et la barre supérieure mobile étroite.

### Sécurité & Confidentialité
- **Toutes les Plateformes :**
  - Catalogue unifié **`CC-*`**, nettoyage automatique des e-mails/jetons dans les logs, contexte utilisateur optionnel et bascule externe vers **GitHub Issues** en cas d'échec Formspree.

### Documentation & CI/CD
- **Toutes les Plateformes, Site Web & CI :**
  - Création de `WARNINGS.md` et `ERRORS_GUIDE.md`, clôture des écarts dans `MISSING_FEATURES.md`, migration du site (`site/`) vers Formspree avec détection probable de code d'erreur et ajout du lien `/Applications` dans le `.dmg` macOS.

## [0.5.1] - 2026-12-16

### Fonctionnalités Implémentées
- **Toutes Plateformes :**
  - **Nouvelles Périodes Graphiques (`15d`, `3m`, `6m`) :** Ajout de **15 jours**, **Trimestre (`3m`)** et **Semestre (`6m`)** sur toutes les sources compatibles et dans les 6 langues (`1h → 24h → Semaine → 15 jours → Mois → Trimestre → Semestre → Année → Décennie → 15 ans → 20 ans → 30 ans → Personnalisé`).
  - **Icône Graphiques Unifiée & Panneau Rétractable `?` Aide :** Remplacement du bouton texte *« Simple / Avancé »* par l'**icône graphique** d'Android avec infobulle *« Afficher les graphiques »* (renommage du mode en **Graphiques** dans les 6 langues) et ajout du bouton **`?` Aide** entre Graphiques et Paramètres ouvrant juste en dessous le panneau rétractable **Raccourcis**. *(Tutoriels interactifs prévus sur la feuille de route.)*
- **Ordinateur (Desktop) :**
  - **Linux (GTK 4) & Windows / macOS (Flutter Desktop) :**
    - Ajout des raccourcis `Ctrl+G` (Graphiques) et `Ctrl+H` (`?` Aide).
    - Suppression du bouton calculatrice supérieur et affichage de l'icône **à l'intérieur** du champ actif (`Manuel` par défaut au clic sur l'icône ou `Ctrl+T` ; `Automatique` au focus avec fermeture hors champ) et ajout du bouton **`Réduire ↑`** sous le pavé.

### Améliorations & Expérience Utilisateur (UX)
- **Toutes Plateformes :**
  - **Période Initiale `Année` & Comportement Unifié de la Calculatrice :** Passage de la période par défaut initiale de `Semaine` à **`Année` (`year`)** et unification de **Comportement de la calculatrice** sous **Paramètres → Général → Comportement de l'app** sur ordinateur et mobile.
  - **Paramètres Réorganisés & Libellés Explicites :** Onglet **Général** structuré en **Comportement de l'app**, **Sources et Graphiques** et **Mises à jour et diagnostics** ; onglet **Apparence** structuré en **Comportement d'affichage** (*Langue → Format de date → Format de l'heure → Mode d'affichage par défaut → Affichage des devises → Décimales → Zoom %*) et **Couleurs et thèmes** (distinction des libellés en **Couleur d'accentuation personnalisée** et **Couleur de police personnalisée**).
  - **Changelogs Harmonisés dans les 6 Langues :** Alignement 1:1 des 5 Changelogs traduits (`pt_BR`, `es`, `de`, `fr`, `ja`) sur la structure anglaise (`coincalc-linux-changelog-standard`) et localisation complète du Changelog intégré sous Android Kotlin dans les 6 langues.
- **Ordinateur (Desktop) :**
  - **Linux (GTK 4) & Windows / macOS (Flutter) :** Suppression de la barre web (`🌐 [...]`) et des liens relatifs Markdown bruts dans le lecteur hors ligne.

### Corrections de Bugs
- **Toutes Plateformes :**
  - **Exactitude de la Limite 30 Ans sur Yahoo (`30y`) :** Suppression de `30y` non pris en charge sur **Yahoo Finance** et **Yahoo Crypto** (séries démarrant en nov. 2003), grisant et désactivant proprement `30 ans` sous l'Option B.

### Performances
- **Toutes Plateformes :**
  - **Découpage BCB PTAX sur 30 Ans (`30y`) :** Segmentation des requêtes historiques **BCB PTAX** en fenêtres d'au plus `10` ans avec `$select=cotacaoVenda,dataHoraCotacao` sous `2 Mo` afin d'afficher de vrais **30 ans (1996–2026)**.

## [0.5.0] - 2026-12-16

### Fonctionnalités Implémentées
- **Toutes Plateformes :**
  - **Périodes à Long Terme (`15y`, `20y`, `30y`) & Plage Personnalisée :** Prise en charge de **15 ans**, **20 ans**, **30 ans** et **Plage personnalisée** sur Yahoo Finance, Yahoo Crypto, Frankfurter (depuis 1999), BCB PTAX (`$top=15000`), Bank of Canada et Binance tout en préservant l'affichage graphique avec Wise et en grisant/désactivant les périodes non supportées (Option B).
  - **Changement de Source Graphique Manuel/Auto & Liste Intelligente :** Ajout dans **Général** de **Changement automatique de source des graphiques** (**Manuel** par défaut) ; sans données en mode Manuel, CoinCalc sonde les sources gratuites et propose une liste déroulante opaque des seules sources disponibles (en conservant les réglages Wise).
  - **Formatage Global de Date & Heure Selon la Langue :** Horodatages de statut, axe X/infobulles du graphique, sélecteurs de date et journaux s'adaptent dynamiquement à la langue active et aux nouveaux sélecteurs d'**Apparence** (**Format de date** : `Automatique`, `Européen JJ/MM/AAAA`, `Américain MM/JJ/AAAA` ; **Format de l'heure** : `Automatique`, `24 heures`, `12 heures AM/PM`).
- **Ordinateur (Desktop) :**
  - **Linux (GTK 4), Windows & macOS (Flutter) :** Champs de saisie masqués avec barres `/` dessinées (`JJ/MM/AAAA` / `MM/JJ/AAAA`) synchronisés avec un calendrier contextuel intégré.
- **Mobile :**
  - **Android (Kotlin) & iOS (Flutter) :** Sélecteurs de dates natifs du système pour la plage personnalisée.

### Améliorations & UX
- **Toutes Plateformes :**
  - **Validation Stricte des Dates & Ordre d'Apparence :** Inverser `Date de début < Date de fin` affiche un message rouge encadré adapté au thème ; `auto_fallback_source` limité aux cotations numériques uniquement ; **Affichage des devises** déplacé en **1re position** dans **Paramètres → Apparence** sous GTK 4, Flutter et Android Kotlin.

## [0.4.4.1] - 2026-12-15 (Android)

### Améliorations & UX
- **Mobile :**
  - **Android (Kotlin) :** Refonte des liens de la fenêtre **À propos** (`Site officiel`, `GitHub`, `Flathub` et `Autres plateformes` rétractable) en cartes arrondies regroupées façon Libadwaita/Zorin (`16.dp` extérieur / `6.dp` intérieur, espacement `3.dp`) avec teinte contrastée (`#242A38` sombre / `#E7ECF5` clair). *(Linux & iOS restent sur `0.4.4` ; Windows & macOS sur `0.4.3.2`.)*

### Corrections de Bugs
- **Mobile :**
  - **Android (Kotlin) :** Définition de `opaqueSurface` pour les jetons `surfaceContainer*` du thème Glass et de `containerColor` opaque explicite (`tonalElevation = 0.dp`) sur les 9 `DropdownMenu` Android (période du graphique, sélecteur d'en-tête et Paramètres), supprimant toute transparence dans les menus déroulants tout en préservant l'effet verre des cartes.

## [0.4.4] - 2026-12-15 (Linux, Android & iOS)

### Fonctionnalités Implémentées
- **Ordinateur (Desktop) :**
  - **Linux (GTK 4) :** Ajout de l'option **Maintenir le contraste automatique** dans **Apparence** (activée par défaut), adaptant cartes, bordures, textes secondaires et lisibilité (`WCAG >= 4.2:1`) pour les fonds personnalisés clairs ou sombres.
- **Mobile :**
  - **Android (Kotlin) :** Ajout de l'option **Maintenir le contraste automatique** dans **Apparence** (activée par défaut) garantissant un contraste `WCAG >= 4.2:1` sur les fonds Glass ou personnalisés.

### Améliorations & UX
- **Ordinateur (Desktop) :**
  - **Linux (GTK 4) :** Rendu Pango complet du Changelog Markdown (titres, gras/italique, code inline, listes, liens), visionneuse Licence dans un `Gtk.TextView` défilant sans présélection de texte et suppression de la teinte bleue d'accentuation sur **Autres plateformes** dans À propos.
- **Mobile :**
  - **Android (Kotlin) & iOS (Flutter) :** Orientation vers le haut (`↑`) de l'icône du bouton **Réduire** sous la calculatrice. *(Versions isolées `v0.4.4` pour Linux, Android et iOS ; Windows et macOS restent en `0.4.3.2`.)*

### Corrections de Bugs
- **Mobile :**
  - **Android (Kotlin) :** Restauration de la boîte modale **À propos** (`AlertDialog` comme Licence et Changelog) avec le PNG `R.drawable.ic_launcher_fg`, corrigeant le plantage XML d'icône adaptative sous Compose.

## [0.4.3.2] - 2026-12-15

### Fonctionnalités Implémentées
- **Toutes Plateformes :**
  - **Notification de Version à Jour :** Confirmation explicite affichant le numéro de version actif lorsque l'application est déjà à jour.
- **Mobile :**
  - **Android (Kotlin) & iOS (Flutter) :** Bouton **Réduire** en bas du clavier interne, fermeture au toucher hors des champs et page **À propos** dédiée avec flèche retour (`←`), Site officiel, GitHub, Flathub et Autres plateformes rétractable.

### Améliorations & UX
- **Toutes Plateformes :**
  - **Libellés Clarifiés (PT-BR & ES) :** Clarification de `auto_fallback` vers *« Trocar fonte de cotação automaticamente »* (Portugais) et *« Cambiar fuente de cotización automáticamente »* (Espagnol) ; libellé français conservé.
  - **Résilience des Mises à Jour :** Repli par redirection web directe des GitHub Releases évitant les faux positifs de limite d'API.
- **Ordinateur (Desktop) :**
  - **Windows & macOS (Flutter) :** Mise à jour de `buildTheme` pour que la couleur de police personnalisée teinte également les icônes et libellés secondaires.
- **Mobile :**
  - **Android (Kotlin) :** Propagation de `LocalContentColor` sur le `Scaffold` racine et les surfaces translucides (flèche `⇄`, *« Avec taxe (Wise) »*, icônes) et panneaux de Paramètres **100 % opaques**.
  - **iOS (Flutter) :** Couleur de police personnalisée appliquée aux icônes et libellés secondaires via `buildTheme`.

### Corrections de Bugs
- **Ordinateur (Desktop) :**
  - **Linux (GTK 4) :** L'inversion de devises (`⇄`) actualise désormais le graphique en Mode Avancé.
  - **Windows & macOS (Flutter) :** Correction de `getPairRate()` et de l'inversion (`⇄`) conservant la valeur haute fixe, permutant les échelles, recalculant aussitôt les champs inférieurs et actualisant les frais Wise.
- **Mobile :**
  - **Android (Kotlin) & iOS (Flutter) :** Correction de `getPairRate()` et `⇄` (montant supérieur conservé, échange des échelles, recalcul immédiat et mise à jour Wise).

## [0.4.3.1] - 2026-12-15

### Fonctionnalités Implémentées
- **Toutes Plateformes :**
  - **Site Officiel & Menu « Autres plateformes » dans À propos :** Lien cliquable **Site officiel** (`https://tebaldimaster.github.io/CoinCalc/`) placé au-dessus de GitHub et remplacement de `Mobile` par le menu rétractable **Autres plateformes** filtrant la plateforme courante vers la page de téléchargements.

### Améliorations & UX
- **Ordinateur (Desktop) :**
  - **Linux (GTK 4) :** Marge inférieure élargie et redimensionnement dynamique de la fenêtre À propos lors de l'ouverture/fermeture d'**Autres plateformes**.

## [0.4.3] - 2026-12-15

### Fonctionnalités Implémentées
- **Toutes Plateformes :**
  - **Icône Unifiée, Format `Code — Nom` & Fond Personnalisable :** Conversion de [`assets/coincalc.svg`](../assets/coincalc.svg) en `.png`, `.ico` et `mipmap-*` pour **Linux**, **Windows**, **macOS**, **Android** et **iOS** ; affichage par défaut **`Code — Nom`** configurable en **Apparence** (*Code uniquement*, *Code et nom*, *Nom uniquement*) avec **Couleur d'arrière-plan** (`Auto / Personnalisée`).
  - **Pop-up de Mise à Jour & Reprise sur Échec :** Alerte au démarrage (**Mettre à jour**, **Me le rappeler plus tard**, **Annuler**), bannière dans Paramètres (**actuelle → nouvelle**, résumé, **Voir les changements**) et dialogue d'échec (**Signaler l'erreur**, **Réessayer**).
- **Ordinateur (Desktop) :**
  - **Windows & macOS (Flutter) :** Ajout des historiques `bcb`, `boc`, `kraken` et `yahoo_crypto` avec infobulles interactives dans Flutter.
- **Mobile :**
  - **Android (Kotlin) :** Thème sombre **Glass** par défaut (inspiré de Semifusa Android Player avec orbes et onglets **Général**, **Apparence**, **Aide**), **Mode Avancé + graphiques `Canvas`** (`Min`/`Max`/`Var %`, périodes inactives désactivées), 28 devises + 13 cryptos avec recherche, copie, cache hors ligne, journaux, sources (`Yahoo`, `AwesomeAPI`, `BCB`, `BoC`, `Kraken`), option **Calculatrice interne vs Clavier numérique**, bordures nettes sur les sélecteurs et flux guidé d'installation APK.
  - **iOS (Flutter) :** Option mobile **Calculatrice interne vs Clavier numérique**, bordures visibles sur les boutons de devise, graphiques `bcb`/`boc`/`kraken`/`yahoo_crypto` avec infobulles et tutoriel sideload guidé.

### Améliorations & UX
- **Toutes Plateformes :**
  - **Bouton `+` Fiduciaire Uniquement :** `+` n'ajoute jamais de crypto automatiquement et remplace les devises non calculables par une devise fiduciaire compatible.

### Sécurité & Confidentialité
- **Toutes Plateformes :**
  - **Durcissement OWASP :** Journaux privés `0o600` (sans `/tmp`), validation `#RRGGBB` stricte, limites AST/exposants, HTTPS exclusif + garde redirection/`2 Mo` et nettoyage CRLF de `reply_email`.
- **Mobile :**
  - **Android (Kotlin) :** Minification R8, `allowBackup="false"`, `usesCleartextTraffic="false"` et `network_security_config.xml`.

### Documentation & CI/CD
- **Toutes Plateformes, Web & CI :** Ajout de `MISSING_FEATURES.md` et boucles de nouvelle tentative sur les téléversements de releases GitHub Actions.

## [0.4.2] - 2026-12-14

### Fonctionnalités Implémentées
- **Ordinateur (Desktop) :**
  - **Linux (GTK 4) & Windows / macOS (Flutter) :** Historiques OHLC **Kraken** (`Jour`, `Semaine`, `Mois`, `Année`) et période **`Heure (1h)`** ; liste interne Core Features, captures Xvfb automatisées ([`tests/capture_screenshots.py`](../tests/capture_screenshots.py)) et skill `coincalc-verify` sur Linux.

### Corrections de Bugs
- **Toutes Plateformes :**
  - **Correction Wise Petits Montants & Déduction :** Nouvelle tentative à `1000.0` sous le seuil minimal d'API sans déclencher `auto_fallback_source`, ligne dédiée **« Avec taxe »** indiquant **montant et pourcentage déduits** (`-symbole valeur (-pct%)`) et priorité d'opérateurs corrigée dans `fetch_combined_rates`.
- **Ordinateur (Desktop) :**
  - **Linux (GTK 4) & Windows / macOS (Flutter) :**
    - Correction de **CoinGecko** & **Binance** pour **Fiduciaire → Crypto** (inversion auto), pont **Yahoo Finance (Crypto)** `{CRYPTO}-USD` + `USD{FIAT}=X` pour paires hors-USD et repli graphique automatique (`PEARL -> BRL`).
    - **`Jour (24h)`** via `range=2d` ancré sur le dernier point de marché évitant `CC-HIST-002` hors séance forex, alignement crypto-crypto, filtrage Cairo contre `NaN` et gardes de type sur Binance/Kraken/CoinGecko.
    - Erreurs graphiques isolées dans `CC-HIST-002` en conservant les taux en direct, cohérence immédiate du menu des périodes sans oscillation et repli propre vers Mode Simple sur `USD → USD`.
  - **Linux (GTK 4) :** Suppression de la boucle infinie de mise en page/RAM sous GTK 4 (`NEVER` horizontal, ellipse sur taux unitaire, repli immédiat, hauteur proportionnelle) avec redimensionnement propre pour Calculatrice (`Ctrl+T`) et Mode Avancé (`Ctrl+M`).

## [0.4.1] - 2026-12-14

### Fonctionnalités Implémentées
- **Toutes Plateformes :**
  - **Changelog Intégré & Menu Aide Unifié (`Paramètres → Aide`) :** Changelog en 6 langues, **À propos** cliquable et options regroupées (**À propos**, **Raccourcis**, **Envoyer un avis**, **Rechercher des mises à jour**, **Licence**, **Changelog**).
  - **Préférences de Mise à Jour Séparées & Source Auto :** Séparation *Rechercher* / *Installer automatiquement* et activation par défaut de `auto_fallback_source` (ex. CoinGecko pour `PEARL`).
- **Ordinateur (Desktop) :**
  - **Linux (GTK 4) & Windows / macOS (Flutter) :** Regroupement de `[Fiduciaire | Crypto]` et du sélecteur de source dans une pilule arrondie unique.
- **Mobile :**
  - **Android (Kotlin) :** Portage natif initial **Android Kotlin + Jetpack Compose / Material You** (couleurs dynamiques, pilule `[Fiduciaire | Crypto]`, 2–4 devises, sous-unités, évaluateur mathématique, `mailto:`).

### Corrections de Bugs
- **Toutes Plateformes :** Synchronisation automatique de la vue de source, nettoyage d'échelles obsolètes, recalcul immédiat et dialogue `CC-SRC-003` / `CC-NET-001` en cas d'échec.

### Documentation & CI/CD
- **Mobile, Web & CI :** Workflow `.github/workflows/build-android-kotlin.yml` pour génération automatique d'APK.

## [0.4.0] - 2026-12-14

### Fonctionnalités Implémentées
- **Ordinateur (Desktop) :**
  - **Linux (GTK 4) & Windows (Flutter) :** 12 cryptomonnaies & stablecoins + **Pearl (`PEARL`)**, sources crypto simultanées (**CoinGecko**, **Binance**, **Kraken**, **Yahoo Crypto**), interrupteur **Fiduciaire | Crypto** par colonne, sous-unités (`sat`, `Gwei`, `lamport`, `litoshi`), zoom `Ctrl + Scroll` (`75%–150%`), `Ctrl+0`, mise à l'échelle dynamique et aperçu mathématique agrandi de ~4–5 pt.

## [0.3.1] - 2026-12-14

### Fonctionnalités Implémentées
- **Ordinateur (Desktop — Linux GTK 4 & Windows Flutter) :** Renommage **Banco Central do Brasil (PTAX)**, ajout **Bank of Canada** (`boc`) via Valet API, lien **Tebaldi** vers GitHub dans À propos et emplacements visibles pour **GitHub**, **Flathub** et **Mobile**.

### Corrections de Bugs
- **Ordinateur (Desktop — Linux GTK 4 & Windows Flutter) :** Basculer **Avec taxe** sur Wise garde la 1re devise fixe et ne recalcule que les champs 2 à N.

## [0.3.0] - 2026-12-14

### Fonctionnalités Implémentées
- **Toutes Plateformes :** Licence MIT ([LICENSE](../LICENSE)), visionneuse **Licence** dans **Aide** et mention explicite de **Confidentialité** (aucune télémétrie automatique).
- **Ordinateur (Windows) & Mobile (Android & iOS) :** Application **Flutter** (`flutter_app/`, Material 3) avec parité complète (2–4 devises, 6 sources dont Wise avec taxe, calculatrice, graphiques `fl_chart`, 6 langues, cache hors ligne, `mailto:`, journaux).

### Améliorations & UX
- **Ordinateur (Linux GTK 4 & Windows) :** Utilisation de `tempfile.gettempdir()` dans `coincalc/logger.py`.

### Documentation & CI/CD
- **Toutes Plateformes, Web & CI :** READMEs/Changelogs en 6 langues et workflows `build-windows.yml` / `build-flutter.yml`.

## [0.2.0] - 2026-12-14

### Fonctionnalités Implémentées
- **Ordinateur (Desktop):**
  - **Linux (GTK 4) :** Codes d'erreur (`CC-NET-001`, `CC-HIST-002`, `CC-SRC-003`, `CC-UI-004`), dialogue **Signaler l'erreur** avec e-mail de réponse facultatif et `mailto:` incluant journaux ; journaux temporaires/persistants (`persist_logs`, `/tmp/coincalc-session.log`, `data/coincalc.log`, capture `sys.excepthook`), formulaire **Envoyer un avis**, `updater.py` (GitHub Releases, `.deb`, Flathub), `auto_update`, 6 langues et tests unitaires.

## [0.1.0] - 2026-12-14

### Fonctionnalités Implémentées
- **Ordinateur (Desktop):**
  - **Linux (GTK 4 + Libadwaita) :** Interface native Zorin OS / GNOME avec mise à jour au lancement (`Ctrl+R`), cache JSON hors ligne, 2–4 devises (`+`/`×`, recherche, drapeaux, inversion `⇄`, copie valeur/résumé en 1 clic), 6 sources fiduciaires (dont Wise avec frais + IOF), évaluateur AST + pavé (`Ctrl+T`), **Mode Simple** & **Mode Avancé** (`Ctrl+M`, graphiques **Cairo** avec Min/Max/Var % & infobulles), **Paramètres** (`Ctrl+,` / `Ctrl+S`), icône `coincalc.svg` et lanceurs `.desktop`.
