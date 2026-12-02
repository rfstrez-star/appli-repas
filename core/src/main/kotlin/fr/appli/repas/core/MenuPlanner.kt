package fr.appli.repas.core

import kotlin.random.Random

/** Un soir du menu : le plat cuisiné ce soir-là, dont les restes font la gamelle du lendemain midi. */
data class MenuDay(val dayIndex: Int, val recipe: Recipe, val cost: RecipeCost)

data class WeekMenu(val month: Int, val servings: Int, val days: List<MenuDay>) {
    val totalCost: Double get() = days.sumOf { it.cost.total }
}

/**
 * Compose le menu de la semaine : un plat par soir, de saison, peu cher, varié en viandes.
 * Chaque plat fait 6 parts : le dîner et la gamelle du lendemain midi.
 * Les plats dont des ingrédients sont en promotion remontent car leur coût baisse.
 */
class MenuPlanner(private val catalog: Catalog, private val prices: PriceBook) {

    data class Options(
        val month: Int,
        val days: Int = 7,
        val servings: Int = 6,
        /** Budget maximum par part, en euros (null = pas de limite). */
        val maxCostPerServing: Double? = null,
        /** Recettes à ne pas proposer (déjà mangées récemment, pas aimées...). */
        val exclude: Set<String> = emptySet(),
        /** Au plus ce nombre de plats avec la même viande dans la semaine. */
        val maxPerProtein: Int = 2,
        val seed: Long = 0L,
    )

    /** Note d'une recette : plus elle est haute, plus la recette est intéressante ce mois-ci. */
    fun score(recipe: Recipe, month: Int, servings: Int = 6): Double {
        val cost = prices.costOf(recipe, catalog, servings).perServing
        val seasonBonus = if (catalog.highlightsSeason(recipe, month)) 1.0 else 0.0
        val promoBonus = 0.4 * recipe.ingredients.count { prices.quote(it.id).promo }
        return seasonBonus + promoBonus - cost / 2.0
    }

    fun candidates(options: Options): List<Recipe> =
        catalog.recipes.filter { r ->
            r.category == Category.PLAT &&
                r.id !in options.exclude &&
                catalog.isInSeason(r, options.month) &&
                (options.maxCostPerServing == null ||
                    prices.costOf(r, catalog, options.servings).perServing <= options.maxCostPerServing)
        }

    fun plan(options: Options, already: List<Recipe> = emptyList()): WeekMenu {
        val random = Random(options.seed)
        val pool = candidates(options)
            .map { it to score(it, options.month, options.servings) + random.nextDouble(0.0, 0.8) }
            .sortedByDescending { it.second }
            .map { it.first }
            .toMutableList()

        val chosen = mutableListOf<Recipe>()
        fun count(p: Protein?) = (already + chosen).count { it.protein != null && it.protein == p }
        while (chosen.size < options.days && pool.isNotEmpty()) {
            val previous = chosen.lastOrNull()?.protein
            val next = pool.firstOrNull { r ->
                r.protein == null || (count(r.protein) < options.maxPerProtein && r.protein != previous)
            } ?: pool.firstOrNull { r -> r.protein == null || r.protein != previous } ?: pool.first()
            pool.remove(next)
            chosen += next
        }
        val days = chosen.mapIndexed { i, r -> MenuDay(i, r, prices.costOf(r, catalog, options.servings)) }
        return WeekMenu(options.month, options.servings, days)
    }

    /** Remplace un soir du menu par une autre recette, en gardant la variété des viandes. */
    fun swap(menu: WeekMenu, dayIndex: Int, seed: Long): WeekMenu {
        val others = menu.days.filter { it.dayIndex != dayIndex }.map { it.recipe }
        val replacement = plan(
            Options(month = menu.month, days = 1, servings = menu.servings,
                exclude = menu.days.map { it.recipe.id }.toSet(), seed = seed),
            already = others,
        ).days.firstOrNull() ?: return menu
        return menu.copy(days = menu.days.map { if (it.dayIndex == dayIndex) replacement.copy(dayIndex = dayIndex) else it })
    }
}
