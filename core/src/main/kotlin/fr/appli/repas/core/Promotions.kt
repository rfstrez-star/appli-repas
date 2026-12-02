package fr.appli.repas.core

import kotlinx.serialization.Serializable
import java.time.LocalDate

/** Magasin suivi par l'application. */
@Serializable
data class Store(
    val id: String,
    val name: String,
    val town: String,
    /** Page des promotions ou du prospectus en ligne du magasin. */
    val promoUrl: String,
)

/**
 * Une promotion repérée dans un magasin : relevée automatiquement, saisie à la main
 * ou lue sur la photo d'un prospectus.
 */
@Serializable
data class Promotion(
    val id: String,
    val storeId: String,
    /** Libellé tel qu'il apparaît dans le prospectus. */
    val label: String,
    /** Ingrédient du catalogue concerné, s'il a été reconnu. */
    val ingredientId: String? = null,
    /** Prix promo ramené à l'unité de l'ingrédient (€/kg, €/L ou €/pièce), si connu. */
    val unitPrice: Double? = null,
    /** Texte de l'offre : « -30 % », « 2 achetés = 1 offert »... */
    val offer: String? = null,
    /** Dates au format AAAA-MM-JJ. */
    val startDate: String,
    val endDate: String,
    val source: Source = Source.MANUEL,
) {
    @Serializable
    enum class Source { MANUEL, PHOTO, AUTOMATIQUE }

    fun isActive(today: LocalDate): Boolean =
        !today.isBefore(LocalDate.parse(startDate)) && !today.isAfter(LocalDate.parse(endDate))

    fun daysLeft(today: LocalDate): Long = java.time.temporal.ChronoUnit.DAYS.between(today, LocalDate.parse(endDate))
}

object PromotionMatcher {

    /** Mots du libellé à ignorer pour reconnaître un ingrédient. */
    private val stopWords = setOf("de", "du", "des", "la", "le", "les", "au", "aux", "en", "et", "a", "l", "d", "x")

    private fun normalize(s: String): String =
        java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace("œ", "oe")
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex(" +"), " ")
            .trim()

    private fun words(s: String): Set<String> =
        normalize(s).split(' ').filter { it.length > 1 && it !in stopWords }
            .map { it.removeSuffix("s").removeSuffix("x") }.toSet()

    /**
     * Devine l'ingrédient du catalogue qui correspond au libellé d'une promotion
     * (« Filet de colin MSC 400 g » → colin). Renvoie null si rien ne correspond assez.
     */
    fun guessIngredient(label: String, catalog: Catalog): Ingredient? {
        val labelWords = words(label)
        if (labelWords.isEmpty()) return null
        return catalog.ingredients.values
            .map { ing ->
                val nameWords = words(ing.name.substringBefore("(")) + words(ing.id.replace('_', ' '))
                val common = nameWords.count { it in labelWords }
                ing to common.toDouble() / nameWords.size.coerceAtLeast(1)
            }
            .filter { it.second >= 0.5 }
            .maxByOrNull { it.second }
            ?.first
    }

    /** Prix à appliquer : la meilleure promo active pour chaque ingrédient. */
    fun bestQuotes(promos: List<Promotion>, stores: List<Store>, today: LocalDate): Map<String, PriceQuote> =
        promos.filter { it.ingredientId != null && it.unitPrice != null && it.isActive(today) }
            .groupBy { it.ingredientId!! }
            .mapValues { (_, list) ->
                val best = list.minBy { it.unitPrice!! }
                PriceQuote(best.unitPrice!!, stores.firstOrNull { it.id == best.storeId }?.let { "${it.name} ${it.town}" }, promo = true)
            }

    /** Promotions actives qui concernent au moins une recette du catalogue (celles à ne pas rater). */
    fun relevant(promos: List<Promotion>, catalog: Catalog, today: LocalDate): List<Pair<Promotion, List<Recipe>>> =
        promos.filter { it.isActive(today) && it.ingredientId != null }
            .map { p -> p to catalog.recipes.filter { r -> r.ingredients.any { it.id == p.ingredientId } } }
            .filter { it.second.isNotEmpty() }
            .sortedBy { it.first.endDate }
}

object Stores {
    /** Pages qui regroupent les prospectus de toutes les enseignes d'une ville. */
    val CATALOGUES_BY_TOWN = mapOf(
        "Vinay" to "https://www.bonial.fr/Vinay",
        "Saint-Marcellin" to "https://www.bonial.fr/Saint-Marcellin",
    )

    /** Magasins autour de Têche retenus avec Fred (Tullins retiré). */
    val DEFAULT = listOf(
        Store("superu_vinay", "Super U", "Vinay", "https://www.coursesu.com/"),
        Store("superu_stmarcellin", "Super U", "Saint-Marcellin", "https://www.coursesu.com/"),
        Store("leclerc_chatte", "E.Leclerc", "Chatte", "https://www.e.leclerc/"),
        Store("intermarche_stmarcellin", "Intermarché Super", "Saint-Marcellin", "https://www.intermarche.com/"),
        Store("lidl_stmarcellin", "Lidl", "Saint-Marcellin", "https://www.lidl.fr/"),
        Store("carrefour_market_vinay", "Carrefour Market", "Vinay", "https://www.carrefour.fr/"),
        Store("netto_vinay", "Netto", "Vinay", "https://www.netto.fr/"),
        Store("colruyt_stmarcellin", "Colruyt", "Saint-Marcellin", "https://www.colruyt.fr/"),
    )
}
