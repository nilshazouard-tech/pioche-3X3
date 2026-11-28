# Pioche Colossale ⛏️

Mod Minecraft **Fabric 1.21.11** — une pioche en netherite enchantée qui mine en **3×3** et se désintègre après **24 h**. Fonctionne en survie et sur un serveur multijoueur.

## Télécharger le mod

Le fichier prêt à l'emploi est : **[releases/megapickaxe-1.0.0.jar](releases/megapickaxe-1.0.0.jar)**

1. Ouvre le dossier `releases/` du dépôt.
2. Clique sur `megapickaxe-1.0.0.jar` puis sur le bouton **Download raw file**.

## Installation

1. Installe [Fabric Loader](https://fabricmc.net/use/installer/) pour Minecraft **1.21.11** (client **et** serveur).
2. Télécharge [Fabric API](https://modrinth.com/mod/fabric-api) (version 1.21.11) et mets-la dans `mods/`.
3. Mets `megapickaxe-1.0.0.jar` dans le dossier `mods/` du client **et** du serveur.
4. Lance le jeu !

## Le mod en détail

| Fonctionnalité | Description |
|---|---|
| Apparence | Pioche en netherite avec reflet enchanté permanent, infondable dans la lave |
| Minage 3×3 | Chaque bloc cassé casse les 8 blocs voisins, perpendiculairement à la face visée. **Maintiens Shift (s'accroupir) pour ne casser qu'un seul bloc.** |
| Durée de vie | 24 h à partir du moment où tu la ramasses. À l'expiration : la pioche disparaît avec un message. Le temps restant s'affiche en survolant l'item. |
| Craft | 9 pioches en netherite (sans ordre) → 1 Pioche Colossale |
| Prolonger | Pioche + **lingot de netherite** → +3 h • Pioche + **fragment de netherite** → +1 h (le temps restant est conservé et cumulable) |

## Recettes

- **Craft de la pioche** : grille de craft remplie de 9 pioches en netherite.
- **Extension** : pose la Pioche Colossale + un lingot (ou un fragment) de netherite dans une grille de craft, n'importe où.


## 🎨 Décorations de forge (comme les armures)

6 **modèles de forge** permettent de colorer la tête de la Pioche Colossale via la **table de forge** (comme les finitions d'armure) :

| Modèle | Matériau requis | Couleur |
|---|---|---|
| Rubis | Redstone | Rouge |
| Saphir | Lapis-lazuli | Bleu |
| Émeraude | Émeraude | Vert |
| Soleil | Lingot d'or | Jaune |
| Améthyste | Éclat d'améthyste | Violet |
| Ombre | Obsidienne | Violet sombre |

- **Où trouver les modèles ?** Les **villageois forgerons d'outils** (niveau compagnon) les vendent contre **10 émeraudes**.
- **Application** : table de forge → modèle de forge + Pioche Colossale + le matériau de la couleur.
- Le temps de vie restant est conservé. La décoration est purement visuelle.

## Compiler soi-même (optionnel)

```bash
./gradlew build
# résultat : build/libs/megapickaxe-1.0.0.jar
```
