package fr.appli.repas.core

/**
 * Prix connus des ingrédients. Au départ, les prix de référence du catalogue ;
 * plus tard, les prix et promotions relevés dans les drives et prospectus
 * viendront remplacer ces valeurs via [overrides].
 */
class PriceBook(
    private val catalog: Catalog,
    private val overrides: Map<String, PriceQuote> = emptyMap(),
) {
    fun quote(ingredientId: String): PriceQuote =
        overrides[ingredientId] ?: PriceQuote(catalog.ingredient(ingredientId).refPrice, store = null, promo = false)

    fun withOverrides(newOverrides: Map<String, PriceQuote>) = PriceBook(catalog, overrides + newOverrides)
}

/** Prix unitaire (€/kg, €/L ou €/pièce) et son origine. */
data class PriceQuote(val unitPrice: Double, val store: String?, val promo: Boolean)

data class RecipeCost(val total: Double, val perServing: Double, val promoIngredients: List<String>)

fun PriceBook.costOf(recipe: Recipe, catalog: Catalog, servings: Int = recipe.servings): RecipeCost {
    val factor = servings.toDouble() / recipe.servings
    var total = 0.0
    val promos = mutableListOf<String>()
    for (ri in recipe.ingredients) {
        val q = quote(ri.id)
        total += ri.qty * factor * q.unitPrice
        if (q.promo) promos += catalog.ingredient(ri.id).name
    }
    return RecipeCost(total, total / servings, promos)
}
