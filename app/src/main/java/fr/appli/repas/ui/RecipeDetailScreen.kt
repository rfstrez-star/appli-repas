package fr.appli.repas.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.appli.repas.core.Catalog
import fr.appli.repas.core.PriceBook
import fr.appli.repas.core.Recipe
import fr.appli.repas.core.costOf

@Composable
fun RecipeDetailScreen(catalog: Catalog, prices: PriceBook, recipe: Recipe, onBack: () -> Unit) {
    val cost = prices.costOf(recipe, catalog)

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Retour") }
                Text(recipe.name, style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                listOfNotNull(
                    recipe.region,
                    recipe.difficulty,
                    "préparation ${recipe.prepMinutes} min",
                    if (recipe.cookMinutes > 0) "cuisson ${duration(recipe.cookMinutes)}" else null,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "${recipe.servings} parts (dîner + gamelle) : ${euros(cost.total)}, soit ${euros(cost.perServing)} la part",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                "De saison : ${seasonLabel(catalog.seasonMonths(recipe))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (recipe.equipment.isNotEmpty()) {
            item { Section("Ustensiles") }
            items(recipe.equipment) { Text("• $it") }
        }
        item { Section("Ingrédients pour ${recipe.servings} parts") }
        items(recipe.ingredients) { ri ->
            val ing = catalog.ingredient(ri.id)
            val quote = prices.quote(ri.id)
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(ing.name)
                    ri.note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    if (quote.promo) {
                        Text("En promo chez ${quote.store ?: "un magasin"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
                Text(kitchenQuantity(ing, ri.qty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider()
        }
        item { Section("Préparation") }
        itemsIndexed(recipe.steps) { i, step ->
            Row(Modifier.padding(vertical = 4.dp)) {
                Text("${i + 1}.", Modifier.padding(end = 8.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
                Text(step)
            }
        }
        recipe.storage?.let { item { InfoCard("Conservation", it) } }
        recipe.reheat?.let { item { InfoCard("Pour la gamelle du lendemain", it) } }
        recipe.tip?.let { item { InfoCard("Astuce", it) } }
    }
}

@Composable
private fun Section(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp))
}

@Composable
private fun InfoCard(title: String, text: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun duration(minutes: Int): String =
    if (minutes < 60) "$minutes min" else "${minutes / 60} h" + (if (minutes % 60 > 0) " ${minutes % 60}" else "")
