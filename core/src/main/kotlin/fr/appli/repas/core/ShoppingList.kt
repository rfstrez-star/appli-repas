package fr.appli.repas.core

import kotlin.math.ceil

data class ShoppingLine(
    val ingredient: Ingredient,
    val quantity: Double,
    val estimatedCost: Double,
    val quote: PriceQuote,
) {
    /** Quantité lisible : « 1,2 kg », « 3 pièces », « 250 g ». */
    val displayQuantity: String
        get() = when (ingredient.unit) {
            Measure.KG -> if (quantity < 1.0) "${roundTo(quantity * 1000, 50)} g" else "${fmt(quantity)} kg"
            Measure.L -> if (quantity < 1.0) "${roundTo(quantity * 100, 5)} cl" else "${fmt(quantity)} L"
            Measure.PIECE -> {
                val n = ceil(quantity - 1e-9).toInt().coerceAtLeast(1)
                if (n > 1) "$n" else "1"
            }
        }

    private fun roundTo(v: Double, step: Int): Int = (ceil(v / step) * step).toInt().coerceAtLeast(step)
    private fun fmt(v: Double): String = String.format(java.util.Locale.FRANCE, "%.1f", v).removeSuffix(",0")
}

data class ShoppingList(val lines: List<ShoppingLine>) {
    val byAisle: Map<Aisle, List<ShoppingLine>> =
        lines.filterNot { it.ingredient.staple }.groupBy { it.ingredient.aisle }.toSortedMap()
    val staples: List<ShoppingLine> = lines.filter { it.ingredient.staple }
    val totalCost: Double = lines.filterNot { it.ingredient.staple }.sumOf { it.estimatedCost }
}

object ShoppingListBuilder {
    fun build(recipes: List<Pair<Recipe, Int>>, catalog: Catalog, prices: PriceBook): ShoppingList {
        val totals = linkedMapOf<String, Double>()
        for ((recipe, servings) in recipes) {
            val factor = servings.toDouble() / recipe.servings
            for (ri in recipe.ingredients) totals[ri.id] = (totals[ri.id] ?: 0.0) + ri.qty * factor
        }
        val lines = totals.map { (id, qty) ->
            val ing = catalog.ingredient(id)
            val quote = prices.quote(id)
            // Les pièces s'achètent entières.
            val buyQty = if (ing.unit == Measure.PIECE) ceil(qty - 1e-9) else qty
            ShoppingLine(ing, qty, buyQty * quote.unitPrice, quote)
        }.sortedBy { it.ingredient.name }
        return ShoppingList(lines)
    }

    fun fromMenu(menu: WeekMenu, catalog: Catalog, prices: PriceBook): ShoppingList =
        build(menu.days.map { it.recipe to menu.servings }, catalog, prices)
}
