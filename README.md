<div align="center">

# 🎰 La Papeterie — Casino

**Des jetons de casino et une caisse de change : les euros de La Papeterie - Économie deviennent la seule mise acceptée par MineVegas Casino.**

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-62B47A)
![Forge](https://img.shields.io/badge/Forge-47.x-E04E14)
![Java](https://img.shields.io/badge/Java-17-007396)
![Version](https://img.shields.io/badge/version-1.2.2-6C5CE7)
![Licence](https://img.shields.io/badge/licence-All%20Rights%20Reserved-lightgrey)

</div>

---

## Sommaire

- [Fonctionnalités](#-fonctionnalités)
- [Installation](#-installation)
- [Prise en main](#-prise-en-main)
- [Jetons](#-jetons)
- [Commandes et configuration](#-commandes-et-configuration)
- [Données et compatibilité](#-données-et-compatibilité)
- [Compiler depuis les sources](#-compiler-depuis-les-sources)
- [La suite La Papeterie](#-la-suite-la-papeterie)
- [Crédits et licence](#-crédits-et-licence)

## ✨ Fonctionnalités

### 🪙 Jetons et caisse
- Huit jetons de casino, de **1 €** à **1000 €**, avec leur valeur affichée dans l’infobulle.
- **Caisse du casino** : un bloc qui échange l’argent contre des jetons, et inversement ; elle affiche le solde du compte, le liquide et la valeur des jetons portés.
- Achat de jetons (jusqu’à 576 d’un coup) **en liquide** ou **par carte bancaire avec code**.
- Revente de tous ses jetons, versés **sur le compte bancaire** ou rendus **en liquide**.
- Les paiements et reventes apparaissent dans l’historique bancaire.

### 🎰 Machines MineVegas
- MineVegas Casino n’accepte plus que les jetons comme mise : minerais, lingots, diamants et émeraudes sont refusés.
- Les gains des machines sont calculés en euros et payés avec les plus gros jetons possibles.

### 🃏 Grandes tables
- Trois grandes tables sur plusieurs blocs (roulette, blackjack, poker), avec croupier, cartes et jetons posés visibles sur le tapis.
- Les joueurs s’assoient sur un siège de la table et se lèvent avec « Se lever ».
- La mise de chaque joueur s’affiche sous son pseudo, visible par les autres.
- Les jetons dus aux joueurs partis ou déconnectés leur sont rendus à leur retour.

### 🔴 Roulette européenne
- Jusqu’à **8 joueurs** ; 30 s pour miser (moins si tout le monde est prêt).
- Toutes les mises : plein, cheval, transversale, carré, sixain, douzaine, colonne, chances simples.
- La roue MineVegas tourne en direct sur la table, avec la bille et une caméra qui suit le lancer.
- Gains réels payés en jetons (plein 35:1 … simple 1:1).

### ♠️ Blackjack
- Jusqu’à **4 joueurs** contre le croupier, mises de 1 € à 10 000 €.
- Sabot de 6 jeux, le croupier reste sur tous les 17, blackjack payé 3:2.
- Doublement sur les deux premières cartes.

### ♣️ Poker Texas Hold’em
- No-limit, de **2 à 6 joueurs**, joueur contre joueur : pas de croupier, aucune commission.
- Cave en jetons, recave, tapis gardé sur la table jusqu’à ce que le joueur se lève.
- Six niveaux de blinds (1/2 à 500/1000), choisis par le propriétaire de la table entre deux mains.
- Se coucher, suivre, relancer, tapis ; pots annexes et abattage automatique.

## 📦 Installation

1. Préparez **Minecraft 1.20.1 avec Forge 47.x**.
2. Téléchargez [`lapapeterie_casino-1.2.2.jar`](../../releases/latest) depuis les [Releases](../../releases).
3. Placez le JAR dans `mods/` sur le serveur **et** les clients.
4. Installez aussi [MineVegas Casino](https://modrinth.com/mod/minevegas-casino) 1.1.x et [La Papeterie - Économie](https://github.com/La-Papeterie/LaPapeterie-Economie).

## 🎮 Prise en main

1. Fabriquez la caisse : `or / redstone / or`, `planche / coffre / planche`, `planche ×3`.
2. Posez-la et faites un clic droit dessus : le solde du compte, le liquide et la valeur des jetons portés s’affichent.
3. Choisissez un jeton et une quantité (jusqu’à 576), puis **Payer en liquide** ou saisissez votre code et **Payer par carte**.
4. Pour récupérer votre argent, **Revendre → compte** ou **Revendre → liquide** convertit tous les jetons de l’inventaire.

## 🪙 Jetons

| Jeton | Valeur |
|---|---:|
| Blanc | 1 € |
| Rouge | 5 € |
| Bleu | 10 € |
| Vert | 25 € |
| Orange | 50 € |
| Noir | 100 € |
| Violet | 500 € |
| Or | 1000 € |

## 💬 Commandes et configuration

Le mod ne déclare aucune commande ni fichier de configuration : les échanges se font à la caisse, en jeu.

## 💾 Données et compatibilité

- Le mod ne modifie pas le jar de MineVegas : un mixin remplace la règle de mise de `CasinoBets`.
- L’Économie est appelée par réflexion : sans elle, les jetons existent mais la caisse refuse les échanges.
- **MineVegas Casino 1.1.x est obligatoire** : Forge refuse de démarrer sans lui (les grandes tables utilisent ses modèles).
- Les paiements et reventes apparaissent dans l’historique bancaire (« Casino : … »).

### 🖼️ Qualité des textures

> **Réaliste** : toutes les textures sont redessinées de zéro en 512 px (formes, matières et relief dessinés, rien n'est repris des anciennes textures), dans `lapapeterie_quality/realistic/`.

Les textures sont en **64x64 par défaut** (qualité Moyenne). Avec [La Papeterie - Qualité](https://github.com/La-Papeterie/LaPapeterie-Qualite), chaque joueur choisit la qualité de ce mod : très basse (16x16), basse (32x32), moyenne (64x64), haute (128x128), très haute (256x256) ou ultra (512x512).
Les textures d'origine sont gardées dans `src/main/resources/lapapeterie_quality/very_low/` (16x16) et `low/` (32x32) ; une texture faite à la main pour un niveau se range dans `lapapeterie_quality/<niveau>/assets/...`. Les autres niveaux sont générés par La Papeterie - Qualité.
Pour repasser une texture ajoutée en 64x64 : `java tools/Upscale64.java .` (l'original est sauvegardé automatiquement dans le bon niveau).

## 🛠️ Compiler depuis les sources

Prérequis : **JDK 17**.

```bash
# Windows
./gradlew.bat build

# Linux / macOS
./gradlew build
```

Le JAR est généré dans `build/libs/`.

## 🧩 La suite La Papeterie

La Papeterie est une suite de mods développée par **Bready**, en collaboration avec **Yahiito**. Les projets restent indépendants : leurs dépendances sont indiquées dans chaque dépôt.

| Mod | Auteur | Description |
|---|---|---|
| [La Papeterie - ArchitectureCraft](https://github.com/Bready214/LaPapeterie-ArchitectureCraft) | Bready | Portage 1.20.1 d'ArchitectureCraft : toits, colonnes, arches, fenêtres, escaliers… |
| [La Papeterie - Casino](https://github.com/Bready214/LaPapeterie-Casino) | Bready | Jetons de casino et caisse de change pour MineVegas Casino. |
| [La Papeterie - Multimédia and More](https://github.com/La-Papeterie/LaPapeterie-MultimediaAndMore) | Bready | Téléphones, ordinateurs, télévisions et écrans de cinéma avec un vrai navigateur (ex-MinePhone et CinemaTV). |
| [La Papeterie - ColonyLife](https://github.com/Bready214/LaPapeterie-ColonyLife) | Bready | Citoyens MineColonies vivants : discussions par IA, mémoire, affinité. |
| [La Papeterie - EarthHudFix](https://github.com/Bready214/LaPapeterie-EarthHudFix) | Bready | Masque les lignes de debug d'Earth Platform quand l'écran F3 est fermé. |
| [La Papeterie - Économie](https://github.com/La-Papeterie/LaPapeterie-Economie) | Yahiito | Euros, comptes bancaires, cartes bancaires avec code, distributeurs. |
| [La Papeterie - Electricity](https://github.com/Bready214/LaPapeterie-Electricity) | Bready | Électricité réaliste : volts, ampères, câbles, générateurs, batteries et machines. |
| [La Papeterie - EssentialsX](https://github.com/La-Papeterie/LaPapeterie-EssentialsX) | Yahiito | Commandes essentielles (téléportation, admin, chat, modération) avec rôles et permissions. |
| [La Papeterie - FlenixRoads](https://github.com/Bready214/LaPapeterie-FlenixRoads) | Bready | Portage 1.20.1 de FlenixRoads : routes à hauteur variable, peintures au sol, trottoirs. |
| [La Papeterie - MalisisDoors](https://github.com/Bready214/LaPapeterie-MalisisDoors) | Bready | Portage 1.20.1 de MalisisDoors : portes animées et coulissantes, rideaux, digicode… |
| [La Papeterie - MTR](https://github.com/La-Papeterie/LaPapeterie-MTR) | Yahiito | Addon Minecraft Transit Railway : rails tout droit et rapides, styles de voie, rames, écrans et annonces de gare. |
| [La Papeterie - NoCraft](https://github.com/La-Papeterie/LaPapeterie-NoCraft) | Yahiito | Désactivation des recettes de craft en jeu, par recette ou par mod. |
| [La Papeterie - PersoManager](https://github.com/Bready214/LaPapeterie-PersoManager) | Bready | Création et personnalisation du personnage (taille, carrure, tête, couleur, nom RP). |
| [La Papeterie - Qualité](https://github.com/La-Papeterie/LaPapeterie-Qualite) | Yahiito | Un seul écran pour choisir la qualité des textures de chaque mod, de 16x16 à 512x512. |
| [La Papeterie - Temps](https://github.com/La-Papeterie/LaPapeterie-Temps) | Yahiito | Durée des journées réglable, soleil qui se couche plus tard l'été, calendrier du monde commun aux mods. |
| [La Papeterie - Véhicules](https://github.com/La-Papeterie/LaPapeterie-Vehicules) | Yahiito | Addon Immersive Vehicles : stations-service, radars, avis de contravention, cartes grises. |
| [La Papeterie - WorldGuard](https://github.com/La-Papeterie/LaPapeterie-WorldGuard) | Yahiito | Régions protégées avec flags, membres et règles pour chaque mod installé. |

## 📄 Crédits et licence

Mod développé par **Bready** pour la suite La Papeterie, en complément de MineVegas Casino.

Tous droits réservés.
