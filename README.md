# Repas de saison

Application Android pour composer des menus français, de saison et économiques,
partagée entre les membres d'un foyer, avec suivi des promotions des magasins
autour de Têche (Vinay, Saint-Marcellin, Chatte).

## Ce que fait la version 0.2

- **Menu de la semaine** : un plat par soir, de saison et économique. Chaque
  plat fait **6 parts** : le dîner et la gamelle du lendemain midi. Les viandes
  varient (au plus 2 fois la même dans la semaine, jamais deux soirs de suite).
- **Recettes** : 34 plats de viande ou de poisson qui se réchauffent bien
  (mijotés, gratins, plats en sauce) et 4 desserts. Chaque recette donne les
  ustensiles, les quantités précises avec la découpe, des étapes détaillées
  (temps, températures, repères de cuisson), la conservation et le réchauffage
  de la gamelle.
- **Promos** : saisie d'une promo vue en rayon, lecture d'une photo de
  prospectus sur le téléphone (ML Kit, sans envoi sur internet), liens vers les
  prospectus des magasins, et alerte quotidienne pour les nouvelles promos utiles
  et celles qui se terminent. Les promos font baisser le coût du menu et sont
  signalées dans la liste de courses.
- **Courses** et **Saison** : comme en 0.1.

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
