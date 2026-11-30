package fr.appli.repas.core

import kotlinx.serialization.json.Json

/**
 * Ensemble des ingrédients et recettes connus de l'application.
 * Les données de base sont embarquées dans le module (dossier resources/data).
 */
class Catalog(ingredients: List<Ingredient>, val recipes: List<Recipe>) {

    val ingredients: Map<String, Ingredient> = ingredients.associateBy { it.id }

    init {
        val unknown = recipes.flatMap { r -> r.ingredients.filter { it.id !in this.ingredients }.map { "${r.id}:${it.id}" } }
        require(unknown.isEmpty()) { "Ingrédients inconnus dans les recettes : $unknown" }
        val duplicates = recipes.groupBy { it.id }.filterValues { it.size > 1 }.keys
        require(duplicates.isEmpty()) { "Recettes en double : $duplicates" }
    }

    fun ingredient(id: String): Ingredient = ingredients.getValue(id)

    fun recipe(id: String): Recipe? = recipes.firstOrNull { it.id == id }

    /** Mois où la recette est de saison : ceux où tous ses produits de saison le sont. */
    fun seasonMonths(recipe: Recipe): Set<Int> {
        recipe.months?.let { return it.toSet() }
        return recipe.ingredients
            .map { ingredient(it.id) }
            .filter { it.isSeasonal }
            .fold((1..12).toSet()) { acc, ing -> acc intersect ing.months.toSet() }
    }

    fun isInSeason(recipe: Recipe, month: Int): Boolean = month in seasonMonths(recipe)

    /** Recette qui utilise au moins un produit frais de saison ce mois-ci (pas seulement « disponible toute l'année »). */
    fun highlightsSeason(recipe: Recipe, month: Int): Boolean =
        recipe.ingredients.map { ingredient(it.id) }.any { it.isSeasonal && month in it.months }

    /** Fruits et légumes de saison pour un mois donné. */
    fun seasonalProduce(month: Int): List<Ingredient> =
        ingredients.values
            .filter { it.isSeasonal && month in it.months && (it.aisle == Aisle.FRUITS || it.aisle == Aisle.LEGUMES) }
            .sortedBy { it.name }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun fromJson(ingredientsJson: String, recipesJson: String): Catalog =
            Catalog(json.decodeFromString(ingredientsJson), json.decodeFromString(recipesJson))

        /** Charge les données embarquées dans le module. */
        fun loadDefault(): Catalog {
            fun read(path: String): String =
                Catalog::class.java.getResourceAsStream(path)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("Ressource introuvable : $path")
            return fromJson(read("/data/ingredients.json"), read("/data/recipes.json"))
        }
    }
}
