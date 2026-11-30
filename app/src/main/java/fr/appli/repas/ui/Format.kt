package fr.appli.repas.ui

import fr.appli.repas.core.Ingredient
import fr.appli.repas.core.Measure
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

val MONTHS = listOf(
    "janvier", "février", "mars", "avril", "mai", "juin",
    "juillet", "août", "septembre", "octobre", "novembre", "décembre",
)
val DAYS = listOf("Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche")

fun monthName(m: Int): String = MONTHS[(m - 1).coerceIn(0, 11)]

fun euros(v: Double): String = String.format(Locale.FRANCE, "%.2f €", v)

/** Quantité d'un ingrédient dans une recette, en unité de cuisine. */
fun kitchenQuantity(ing: Ingredient, qty: Double): String = when (ing.unit) {
    Measure.KG -> if (qty < 1.0) "${(qty * 1000).roundToInt()} g" else String.format(Locale.FRANCE, "%.1f kg", qty)
    Measure.L -> if (qty < 1.0) "${(qty * 100).roundToInt()} cl" else String.format(Locale.FRANCE, "%.1f L", qty)
    Measure.PIECE -> when {
        qty < 1.0 -> "un peu"
        qty == ceil(qty) -> qty.toInt().toString()
        else -> String.format(Locale.FRANCE, "%.1f", qty)
    }
}

/** Résumé des mois de saison, ex. « juin à septembre ». */
fun seasonLabel(months: Set<Int>): String {
    if (months.size >= 12) return "toute l'année"
    if (months.isEmpty()) return "hors saison"
    // Trouve le début de la plage (gère le passage décembre → janvier).
    val start = (1..12).firstOrNull { it in months && ((it + 10) % 12 + 1) !in months } ?: months.min()
    var end = start
    while (((end % 12) + 1) in months && ((end % 12) + 1) != start) end = (end % 12) + 1
    val contiguous = generateSequence(start) { if (it == end) null else (it % 12) + 1 }.toSet() == months
    return if (contiguous) "${monthName(start)} à ${monthName(end)}" else months.sorted().joinToString(", ") { monthName(it) }
}
