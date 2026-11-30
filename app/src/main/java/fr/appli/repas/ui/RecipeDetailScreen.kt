package fr.appli.repas.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
fun RecipeDetailScreen(catalog: Catalog, prices: PriceBook, recipe: Recipe, servings: Int, onBack: () -> Unit) {
    val cost = prices.costOf(recipe, catalog, servings)
    val factor = servings.toDouble() / recipe.servings

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Retour") }
                Text(recipe.name, style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                listOfNotNull(
                    recipe.region,
                    "Préparation ${recipe.prepMinutes} min",
                    if (recipe.cookMinutes > 0) "cuisson ${recipe.cookMinutes} min" else null,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "Pour $servings personnes : ${euros(cost.total)} (${euros(cost.perServing)} par personne)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                "De saison : ${seasonLabel(catalog.seasonMonths(recipe))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Text("Ingrédients", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
        }
        items(recipe.ingredients) { ri ->
            val ing = catalog.ingredient(ri.id)
            Row(Modifier.fillMaxWidth()) {
                Text(ing.name, Modifier.weight(1f))
                Text(kitchenQuantity(ing, ri.qty * factor), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider()
        }
        item {
            Text("Préparation", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
        }
        itemsIndexed(recipe.steps) { i, step ->
            Row(Modifier.padding(vertical = 4.dp)) {
                Text("${i + 1}.", Modifier.padding(end = 8.dp), color = MaterialTheme.colorScheme.primary)
                Text(step)
            }
        }
    }
}
