package fr.appli.repas.core

import kotlin.random.Random

data class MenuDay(val dayIndex: Int, val recipe: Recipe, val cost: RecipeCost)

data class WeekMenu(val month: Int, val servings: Int, val days: List<MenuDay>) {
    val totalCost: Double get() = days.sumOf { it.cost.total }
}

/**
 * Compose le menu de la semaine : des plats de saison, peu chers, variés.
 * Les plats en promotion remontent naturellement car leur coût baisse.
 */
class MenuPlanner(private val catalog: Catalog, private val prices: PriceBook) {

    data class Options(
        val month: Int,
        val days: Int = 7,
        val servings: Int = 4,
        /** Budget maximum par portion, en euros (null = pas de limite). */
        val maxCostPerServing: Double? = null,
        /** Recettes à ne pas proposer (déjà mangées récemment, pas aimées...). */
        val exclude: Set<String> = emptySet(),
        val seed: Long = 0L,
    )

    /** Note d'une recette : plus elle est haute, plus la recette est intéressante ce mois-ci. */
    fun score(recipe: Recipe, month: Int, servings: Int = 4): Double {
        val cost = prices.costOf(recipe, catalog, servings).perServing
        val seasonBonus = if (catalog.highlightsSeason(recipe, month)) 1.5 else 0.0
        val promoBonus = 0.3 * recipe.ingredients.count { prices.quote(it.id).promo }
        return seasonBonus + promoBonus - cost / 3.0
    }

    fun candidates(options: Options): List<Recipe> =
        catalog.recipes.filter { r ->
            (r.category == Category.PLAT || r.category == Category.SOUPE) &&
                r.id !in options.exclude &&
                catalog.isInSeason(r, options.month) &&
                (options.maxCostPerServing == null ||
                    prices.costOf(r, catalog, options.servings).perServing <= options.maxCostPerServing)
        }

    fun plan(options: Options): WeekMenu {
        val random = Random(options.seed)
        val pool = candidates(options)
            .map { it to score(it, options.month, options.servings) + random.nextDouble(0.0, 0.6) }
            .sortedByDescending { it.second }
            .map { it.first }
            .toMutableList()

        val chosen = mutableListOf<Recipe>()
        // Variété : on évite deux soupes d'affilée et on limite à 2 soupes par semaine.
        while (chosen.size < options.days && pool.isNotEmpty()) {
            val soups = chosen.count { it.category == Category.SOUPE }
            val next = pool.firstOrNull { r ->
                r.category != Category.SOUPE ||
                    (soups < 2 && chosen.lastOrNull()?.category != Category.SOUPE)
            } ?: pool.first()
            pool.remove(next)
            chosen += next
        }
        val days = chosen.mapIndexed { i, r -> MenuDay(i, r, prices.costOf(r, catalog, options.servings)) }
        return WeekMenu(options.month, options.servings, days)
    }

    /** Remplace un jour du menu par la meilleure recette non encore utilisée. */
    fun swap(menu: WeekMenu, dayIndex: Int, seed: Long): WeekMenu {
        val used = menu.days.map { it.recipe.id }.toSet()
        val replacement = plan(
            Options(month = menu.month, days = 1, servings = menu.servings, exclude = used, seed = seed),
        ).days.firstOrNull() ?: return menu
        return menu.copy(days = menu.days.map { if (it.dayIndex == dayIndex) replacement.copy(dayIndex = dayIndex) else it })
    }
}
