package fr.appli.repas.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.appli.repas.core.Catalog
import fr.appli.repas.core.Category
import fr.appli.repas.core.PriceBook
import fr.appli.repas.core.costOf

@Composable
fun RecipesScreen(catalog: Catalog, prices: PriceBook, month: Int, onOpen: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var seasonOnly by rememberSaveable { mutableStateOf(true) }
    var category by remember { mutableStateOf<Category?>(null) }

    val recipes = catalog.recipes
        .filter { !seasonOnly || catalog.isInSeason(it, month) }
        .filter { category == null || it.category == category }
        .filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
        .map { it to prices.costOf(it, catalog).perServing }
        .sortedBy { it.second }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text("Recettes", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text("Chercher une recette") },
                singleLine = true,
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = seasonOnly, onClick = { seasonOnly = !seasonOnly }, label = { Text("De saison") })
                }
                items(Category.entries) { c ->
                    FilterChip(
                        selected = category == c,
                        onClick = { category = if (category == c) null else c },
                        label = { Text(c.label) },
                    )
                }
            }
        }
        item {
            Text("${recipes.size} recettes, de la moins chère à la plus chère", style = MaterialTheme.typography.bodySmall)
        }
        items(recipes, key = { it.first.id }) { (r, cost) ->
            Card(Modifier.fillMaxWidth().clickable { onOpen(r.id) }) {
                Row(Modifier.padding(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(r.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            listOfNotNull(r.category.label, r.region, "${r.totalMinutes} min").joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(euros(cost), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
