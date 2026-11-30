package fr.appli.repas.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {
    private val catalog = Catalog.loadDefault()
    private val prices = PriceBook(catalog)

    @Test fun `le catalogue se charge et contient assez de recettes`() {
        assertTrue(catalog.recipes.size >= 40)
        catalog.recipes.forEach { assertTrue("${it.id} sans étapes", it.steps.isNotEmpty()) }
    }

    @Test fun `chaque recette est de saison au moins un mois`() {
        catalog.recipes.forEach { assertTrue("${it.id} jamais de saison", catalog.seasonMonths(it).isNotEmpty()) }
    }

    @Test fun `la ratatouille est de saison en aout mais pas en decembre`() {
        val r = catalog.recipe("ratatouille")!!
        assertTrue(catalog.isInSeason(r, 8))
        assertFalse(catalog.isInSeason(r, 12))
    }

    @Test fun `le menu de decembre ne contient que des plats de saison et sans doublon`() {
        for (seed in 0L..20L) {
            val menu = MenuPlanner(catalog, prices).plan(MenuPlanner.Options(month = 12, seed = seed))
            assertEquals(7, menu.days.size)
            assertEquals(7, menu.days.map { it.recipe.id }.toSet().size)
            menu.days.forEach { assertTrue(it.recipe.id, catalog.isInSeason(it.recipe, 12)) }
            assertTrue(menu.days.count { it.recipe.category == Category.SOUPE } <= 2)
        }
    }

    @Test fun `chaque mois permet un menu complet`() {
        for (month in 1..12) {
            val menu = MenuPlanner(catalog, prices).plan(MenuPlanner.Options(month = month))
            assertEquals("mois $month", 7, menu.days.size)
        }
    }

    @Test fun `le budget par portion est respecte`() {
        val menu = MenuPlanner(catalog, prices).plan(MenuPlanner.Options(month = 11, days = 5, maxCostPerServing = 2.5))
        menu.days.forEach { assertTrue(it.recipe.id, it.cost.perServing <= 2.5) }
    }

    @Test fun `une promo fait baisser le cout et remonter la recette`() {
        val r = catalog.recipe("endives_jambon")!!
        val before = prices.costOf(r, catalog)
        val promo = prices.withOverrides(mapOf("jambon" to PriceQuote(6.0, "Super U Vinay", promo = true)))
        val after = promo.costOf(r, catalog)
        assertTrue(after.total < before.total)
        assertEquals(listOf("Jambon blanc"), after.promoIngredients)
        val planner = MenuPlanner(catalog, promo)
        assertTrue(planner.score(r, 12) > MenuPlanner(catalog, prices).score(r, 12))
    }

    @Test fun `la liste de courses additionne les quantites`() {
        val a = catalog.recipe("hachis_parmentier")!!
        val b = catalog.recipe("gratin_dauphinois")!!
        val list = ShoppingListBuilder.build(listOf(a to 4, b to 4), catalog, prices)
        val pdt = list.lines.first { it.ingredient.id == "pomme_de_terre" }
        assertEquals(2.2, pdt.quantity, 1e-9)
        assertEquals("2,2 kg", pdt.displayQuantity)
        assertTrue(list.totalCost > 0)
    }

    @Test fun `les quantites sont mises a l echelle selon le nombre de personnes`() {
        val r = catalog.recipe("crepes")!!
        assertEquals(prices.costOf(r, catalog, 4).total * 2, prices.costOf(r, catalog, 8).total, 1e-9)
    }
}
