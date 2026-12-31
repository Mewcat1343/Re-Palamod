# Re-Palamod

Un mod Minecraft **1.20.1 (Forge)** inspiré de Paladium : minerais, outils et armures, machines, factions, métiers, donjons et gardiens, en solo comme sur un serveur.

Projet de fans, **non affilié** à Paladium Games, à Recube Studios ni à l'équipe de Paladium.

## Installation

1. Installez Forge 47 pour Minecraft 1.20.1.
2. Placez le fichier `.jar` dans le dossier `mods`, chez les joueurs et sur le serveur.

[JEI](https://www.curseforge.com/minecraft/mc-mods/jei) (recettes et pages d'aide) et [Curios](https://www.curseforge.com/minecraft/mc-mods/curios) (emplacements pour les anneaux) sont facultatifs. Avec [VanillaBackport](https://modrinth.com/mod/vanillabackport), le mod ajoute la lance en endium.

## Pour commencer

En jeu, la touche **J** ouvre le choix des fenêtres : métiers, quêtes, passe de saison, faction, boutique, marché, clicker, classement et un guide. Maintenez **Maj** sur un objet pour savoir à quoi il sert.

## Les donjons

Nimbria, Talikus, Vitalys et Manelios : un donjon par métier, en quatre tailles, de un à quatre joueurs. Trouvez une entrée dans l'Overworld ou le Nether, ou fabriquez une porte de donjon. Prenez la **clé** du donjon, une **Invoker Stone** (ou un équipement de donjon) pour survivre aux coups, et un **sac à dos de donjon** pour rapporter le butin.

## Choisir son époque

À la création d'un monde, le **Config Panel** propose six profils : `v4`, `classic` (V8.5, celui par défaut), `v9`, `v10`, `v11` et `current`. Chaque réglage est expliqué : 49 interrupteurs, et 28 quantités dans les réglages avancés.

Le choix est **définitif** pour ce monde, sauf l'**évènement Corruption**, la **voile du deltaplane**, le **contenu de Paladium Bedrock**, **Mini Mod Compat** et l'**équipement de donjon exigé** : le propriétaire du monde et les opérateurs les changent à tout moment dans le Config Panel du menu Échap.

Sur un serveur dédié, le fichier `config/repalamod-server-profile.json` est lu à la création du monde seulement :

```json
{ "preset": "v11" }
```

## Commandes

| Commande | Effet |
|---|---|
| `/menu`, `/jobs`, `/quests`, `/pass`, `/adminshop`, `/market`, `/ranking`, `/clicker`, `/guide` | Ouvrir une fenêtre |
| `/f` | Aide des factions : `create`, `invite`, `join`, `claim`, `sethome`, `home`, `chest`, `deposit`, `ally`, `map`, `top`... |
| `/money`, `/pay`, `/baltop` | Son argent, payer quelqu'un, les plus riches |
| `/sell <prix>` | Met en vente au marché ce que l'on tient |
| `/bounty <joueur> <somme>` | Met la tête d'un joueur à prix |
| `/home`, `/sethome`, `/delhome`, `/homes`, `/spawn` | Voyager |
| `/tpa`, `/tpahere`, `/tpaccept`, `/tpdeny` | Rejoindre un joueur |
| `/event` | Où se passe l'événement en cours |

Pour les opérateurs : `/event start <type>`, `/event stop`, `/money give <joueur> <somme>` et `/mining reset`.

## Changer les prix et les cadeaux

Un pack de données peut remplacer ces fichiers :

- `data/repalamod/repalamod_shop/*.json` : les articles et les prix de la boutique ;
- `data/repalamod/repalamod_pass/season.json` : les cadeaux du passe de saison, 30 au plus.

```json
{ "gifts": [ { "item": "minecraft:diamond", "count": 8, "money": 750 } ] }
```

## Compiler

Il faut Java 17.

```sh
./gradlew build               # le .jar arrive dans build/libs
./gradlew runClient           # lance le jeu avec le mod
./gradlew runGameTestServer   # lance tous les tests en jeu
```

Les nouveautés de chaque version sont dans [CHANGELOG.md](CHANGELOG.md).

## Licence et droits

- Le **code source** est sous licence MIT, voir [LICENSE](LICENSE).
- Les **musiques, sons, textures et polices** n'en font pas partie. Certains appartiennent à leurs propriétaires respectifs, notamment Paladium Games et FuzeIII, et ne peuvent pas être réutilisés sans leur accord.
- Le projet appartient à **Mewcat**. FX y contribue, n'en revendique aucune propriété et n'en est pas responsable.

Pour toute plainte, demande de retrait ou question de droits, adressez-vous à Mewcat, en ouvrant une [issue](https://github.com/Mewcat1343/Re-Palamod/issues).
