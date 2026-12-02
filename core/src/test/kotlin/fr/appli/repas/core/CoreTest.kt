package fr.appli.repas.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CoreTest {
    private val catalog = Catalog.loadDefault()
    private val prices = PriceBook(catalog)

    @Test fun `le catalogue se charge et les plats sont detailles`() {
        val plats = catalog.recipes.filter { it.category == Category.PLAT }
        assertTrue(plats.size >= 30)
        plats.forEach {
            assertEquals("${it.id} : 6 parts", 6, it.servings)
            assertTrue("${it.id} : au moins 3 étapes", it.steps.size >= 3)
            assertNotNull("${it.id} : conservation", it.storage)
            assertNotNull("${it.id} : réchauffage gamelle", it.reheat)
            assertTrue("${it.id} : ustensiles", it.equipment.isNotEmpty())
            assertNotNull("${it.id} : viande ou poisson", it.protein)
        }
    }

    @Test fun `chaque recette est de saison au moins un mois`() {
        catalog.recipes.forEach { assertTrue("${it.id} jamais de saison", catalog.seasonMonths(it).isNotEmpty()) }
    }

    @Test fun `le menu de chaque mois a 7 soirs, sans doublon, de saison et varie en viandes`() {
        for (month in 1..12) for (seed in 0L..10L) {
            val menu = MenuPlanner(catalog, prices).plan(MenuPlanner.Options(month = month, seed = seed))
            assertEquals("mois $month", 7, menu.days.size)
            assertEquals(7, menu.days.map { it.recipe.id }.toSet().size)
            menu.days.forEach {
                assertTrue(it.recipe.id, catalog.isInSeason(it.recipe, month))
                assertEquals(Category.PLAT, it.recipe.category)
            }
            val perProtein = menu.days.groupingBy { it.recipe.protein }.eachCount()
            assertTrue("mois $month : $perProtein", perProtein.values.all { it <= 2 })
            menu.days.zipWithNext().forEach { (a, b) -> assertTrue("deux ${a.recipe.protein} de suite", a.recipe.protein != b.recipe.protein) }
        }
    }

    @Test fun `changer un soir garde la variete`() {
        val planner = MenuPlanner(catalog, prices)
        val menu = planner.plan(MenuPlanner.Options(month = 12, seed = 3))
        val swapped = planner.swap(menu, 2, seed = 9)
        assertEquals(7, swapped.days.map { it.recipe.id }.toSet().size)
        assertTrue(swapped.days[2].recipe.id != menu.days[2].recipe.id)
    }

    @Test fun `une promo fait baisser le cout et remonter la recette`() {
        val r = catalog.recipe("endives_jambon")!!
        val before = prices.costOf(r, catalog)
        val promo = prices.withOverrides(mapOf("jambon" to PriceQuote(6.0, "Super U Vinay", promo = true)))
        val after = promo.costOf(r, catalog)
        assertTrue(after.total < before.total)
        assertEquals(listOf("Jambon blanc"), after.promoIngredients)
        assertTrue(MenuPlanner(catalog, promo).score(r, 12) > MenuPlanner(catalog, prices).score(r, 12))
    }

    @Test fun `la liste de courses additionne les quantites`() {
        val a = catalog.recipe("hachis_parmentier")!!
        val b = catalog.recipe("roti_porc_dauphinois")!!
        val list = ShoppingListBuilder.build(listOf(a to 6, b to 6), catalog, prices)
        val pdt = list.lines.first { it.ingredient.id == "pomme_de_terre" }
        assertEquals(3.1, pdt.quantity, 1e-9)
        assertEquals("3,1 kg", pdt.displayQuantity)
    }

    @Test fun `reconnaissance des ingredients dans un libelle de promo`() {
        assertEquals("colin", PromotionMatcher.guessIngredient("Filets de colin surgelés 1 kg", catalog)?.id)
        assertEquals("lardons", PromotionMatcher.guessIngredient("LARDONS FUMÉS 2x200g", catalog)?.id)
        assertEquals("boeuf_hache", PromotionMatcher.guessIngredient("Bœuf haché 15% MG", catalog)?.id)
        assertNull(PromotionMatcher.guessIngredient("Lessive liquide 3 L", catalog))
    }

    @Test fun `les promos actives qui touchent les recettes sont reperees`() {
        val today = LocalDate.of(2026, 12, 2)
        val promos = listOf(
            Promotion("1", "superu_vinay", "Lardons", "lardons", 6.0, "-30 %", "2026-12-01", "2026-12-07"),
            Promotion("2", "lidl_stmarcellin", "Lardons", "lardons", 5.5, null, "2026-12-01", "2026-12-03"),
            Promotion("3", "lidl_stmarcellin", "Jambon", "jambon", 8.0, null, "2026-11-20", "2026-11-25"),
        )
        val quotes = PromotionMatcher.bestQuotes(promos, Stores.DEFAULT, today)
        assertEquals(5.5, quotes.getValue("lardons").unitPrice, 1e-9)
        assertEquals("Lidl Saint-Marcellin", quotes.getValue("lardons").store)
        assertFalse("jambon" in quotes)
        val relevant = PromotionMatcher.relevant(promos, catalog, today)
        assertEquals(listOf("2", "1"), relevant.map { it.first.id })
        assertTrue(relevant.first().second.isNotEmpty())
    }
}
