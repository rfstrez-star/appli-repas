package fr.appli.repas.core

import kotlinx.serialization.Serializable

/** Unité dans laquelle un ingrédient est acheté et compté. */
@Serializable
enum class Measure(val label: String) { KG("kg"), L("L"), PIECE("pièce") }

/** Rayon du magasin, utilisé pour trier la liste de courses. */
@Serializable
enum class Aisle(val label: String) {
    FRUITS("Fruits"),
    LEGUMES("Légumes"),
    FRAIS("Crèmerie et frais"),
    BOUCHERIE("Boucherie"),
    POISSONNERIE("Poissonnerie"),
    EPICERIE("Épicerie"),
}

@Serializable
data class Ingredient(
    val id: String,
    val name: String,
    val unit: Measure,
    /** Prix de référence en euros par unité (kg, L ou pièce). */
    val refPrice: Double,
    val aisle: Aisle,
    /** Mois de saison (1 à 12). Vide = disponible toute l'année. */
    val months: List<Int> = emptyList(),
    /** Produit de placard (sel, huile...) : affiché à part dans la liste de courses. */
    val staple: Boolean = false,
) {
    val isSeasonal: Boolean get() = months.isNotEmpty()
    fun inSeason(month: Int): Boolean = months.isEmpty() || month in months
}

@Serializable
enum class Category(val label: String) {
    PLAT("Plat"), SOUPE("Soupe"), ENTREE("Entrée"), DESSERT("Dessert")
}

@Serializable
data class RecipeIngredient(
    val id: String,
    val qty: Double,
    /** Précision de préparation : « en cubes de 4 cm », « 3 gousses écrasées »... */
    val note: String? = null,
)

/** Viande ou poisson principal, pour varier le menu de la semaine. */
@Serializable
enum class Protein(val label: String) {
    BOEUF("Bœuf"), PORC("Porc"), VOLAILLE("Volaille"), VEAU("Veau"),
    AGNEAU("Agneau"), LAPIN("Lapin"), POISSON("Poisson"),
}

@Serializable
data class Recipe(
    val id: String,
    val name: String,
    val category: Category,
    val protein: Protein? = null,
    val region: String? = null,
    val difficulty: String = "Facile",
    val prepMinutes: Int,
    val cookMinutes: Int,
    /** Toutes les recettes sont prévues pour 6 parts : le dîner et la gamelle du lendemain midi. */
    val servings: Int = 6,
    /** Saison imposée (ex. moules). Sinon déduite des ingrédients de saison. */
    val months: List<Int>? = null,
    val ingredients: List<RecipeIngredient>,
    val equipment: List<String> = emptyList(),
    val steps: List<String>,
    /** Comment conserver les restes. */
    val storage: String? = null,
    /** Comment réchauffer la part pour la gamelle. */
    val reheat: String? = null,
    val tip: String? = null,
) {
    val totalMinutes: Int get() = prepMinutes + cookMinutes
}
