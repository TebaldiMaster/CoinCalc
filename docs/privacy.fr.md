🌐 [English](privacy.md) | [Português (Brasil)](privacy.pt-BR.md) | [Español](privacy.es.md) | [Deutsch](privacy.de.md) | **Français** | [日本語](privacy.ja.md)

# Politique de confidentialité de CoinCalc

S’applique aux applications CoinCalc 0.5.3. Mise à jour le 23/12/2026.

CoinCalc n’a ni compte, ni publicité, ni suivi d’utilisation. L’application n’a jamais besoin du numéro de votre carte. Ne le saisissez nulle part dans l’application.

## Ce qui reste sur votre appareil

- Les préférences, les devises sélectionnées et le dernier montant saisi.
- Les cartes choisies dans Payer (pays, réseau, émetteur et produit) et les coûts que vous avez saisis.
- Les derniers cours et le catalogue des tarifs de cartes, avec ses copies antérieures.
- Un journal de la session en cours et, après un plantage, un résumé de l’erreur. Les journaux ne sont conservés d’une session à l’autre que si vous activez cette option. Ils sont alors supprimés après 7 jours, sauf si vous désactivez la suppression.

Pour supprimer ces données, effacez les données de l’application ou son dossier de données.

## Ce que l’application envoie

Chaque service ci-dessous reçoit votre adresse IP, comme pour toute connexion à Internet. La plupart des requêtes incluent le nom et la version de l’application.

- **Sources des cours et des graphiques** (Yahoo Finance, AwesomeAPI, Frankfurter, Banco Central do Brasil, Bank of Canada, ExchangeRate-API, CoinGecko, Binance, Kraken) : lors de la mise à jour des cours ou des graphiques. Elles reçoivent les devises et les dates ou la période.
- **Wise :** uniquement lorsque vous le sélectionnez. Il reçoit les devises et un montant : 1 000, ou le montant saisi dans le cas décrit ci-dessous.
- **GitHub :** lorsque l’application cherche une mise à jour ou un nouveau catalogue de tarifs. Il reçoit le nom du fichier demandé. Le catalogue est divisé par devise : GitHub peut donc connaître la devise, mais pas l’émetteur ni la carte. Avec le téléchargement du catalogue **Devises utilisées seulement**, les fichiers demandés montrent quelles devises vous utilisez.
- **Formspree :** uniquement lorsque vous appuyez sur Envoyer dans un formulaire d’avis ou d’erreur. Il reçoit votre message, votre e-mail si vous l’indiquez, la version de l’application et le système. Les rapports d’erreur incluent aussi la source, les devises et le journal récent.

## Le montant envoyé à Wise

Les frais de Wise dépendent du montant. Le montant saisi n’est envoyé que dans **Change**, avec Wise sélectionné et **Avec frais/taxes** activé. **Payer**, les graphiques et la mise à jour du catalogue ne l’envoient jamais.

Dans **Paramètres → Comportement de l'app → Taux de change**, vous pouvez demander une confirmation avant l’envoi ou ne jamais l’envoyer. L’application interroge alors Wise pour 1 000 et calcule les frais en proportion.

## Journaux dans les rapports d’erreur

Le journal contient des sources, des devises et des messages d’erreur. L’application masque le chemin de votre dossier utilisateur et le montant envoyé à Wise, mais ne retire rien d’autre. Lorsque vous ouvrez une issue GitHub depuis l’application, les e-mails sont aussi masqués.

## Vos choix

- Mettre à jour les cours et les tarifs uniquement au clic, ou demander à chaque fois.
- Désactiver la recherche de mises à jour de l’application.
- Utiliser l’application hors ligne, avec des données enregistrées ou vos propres valeurs.

Chaque service a sa propre politique de confidentialité. Pour toute question, ouvrez une issue dans le [dépôt CoinCalc](https://github.com/TebaldiMaster/CoinCalc/issues). Les issues sont publiques : n’y mettez pas de données personnelles.
