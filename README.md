# Repas de saison

Application Android pour composer des menus français, de saison et économiques,
partagée entre les membres d'un foyer, avec suivi des promotions des magasins
autour de Têche (Vinay, Saint-Marcellin, Chatte).

## Ce que fait la version 0.1 (étape 1)

- **Menu de la semaine** : 7 plats de saison, choisis parmi les moins chers, avec
  le coût estimé par personne. Un plat peut être changé d'un geste.
- **Recettes** : 46 recettes françaises (dont des spécialités du Dauphiné :
  gratin dauphinois, ravioles, Saint-Marcellin, gâteau aux noix), filtrables par
  saison et par type, quantités adaptées au nombre de personnes.
- **Saison** : calendrier des fruits et légumes mois par mois (d'après le
  calendrier de l'ADEME).
- **Courses** : liste générée depuis le menu, rangée par rayon, à cocher.

Les prix sont pour l'instant des prix de référence moyens. Les prix et
promotions réels des magasins arrivent à l'étape 3.

## Feuille de route

1. Recettes, saisons, menu de la semaine (cette version, données sur le téléphone)
2. Foyer partagé (Firebase) : comptes, code d'invitation, menu et liste synchronisés
3. Prix et promotions : drives Super U, E.Leclerc (Chatte) et Intermarché,
   promos Lidl depuis lidl.fr, photo de prospectus, Open Prices
4. Fichier APK signé à installer sur les téléphones du foyer

## Organisation du code

- `core/` : module Kotlin pur, testé (`./gradlew :core:test`)
  - `data/ingredients.json` : ingrédients, prix de référence, mois de saison
  - `data/recipes.json` : recettes
  - `MenuPlanner` : choix des plats (saison + coût + promos + variété)
  - `ShoppingListBuilder` : liste de courses
- `app/` : application Android (Kotlin, Jetpack Compose, Material 3)

## Construire

Avec Android Studio : ouvrir le dossier et lancer `app`.

Sur GitHub : chaque envoi sur `main` construit l'APK et le publie dans les
Releases. Pour l'installer sur un téléphone, voir [INSTALLATION.md](INSTALLATION.md).
