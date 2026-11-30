package fr.appli.repas.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MenuScreen(
    state: UiState,
    onNewMenu: () -> Unit,
    onSwap: (Int) -> Unit,
    onServings: (Int) -> Unit,
    onOpenRecipe: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Menu de la semaine", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Plats de saison en ${monthName(state.month)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Coût estimé de la semaine", style = MaterialTheme.typography.labelMedium)
                        Text(euros(state.menu.totalCost), style = MaterialTheme.typography.headlineMedium)
                        val perMeal = if (state.menu.days.isEmpty()) 0.0 else state.menu.totalCost / (state.menu.days.size * state.servings)
                        Text("soit ${euros(perMeal)} par personne et par repas", style = MaterialTheme.typography.bodySmall)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Personnes", style = MaterialTheme.typography.labelMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onServings(state.servings - 1) }) { Icon(Icons.Filled.Remove, "Moins") }
                            Text("${state.servings}", style = MaterialTheme.typography.titleLarge)
                            IconButton(onClick = { onServings(state.servings + 1) }) { Icon(Icons.Filled.Add, "Plus") }
                        }
                    }
                }
            }
        }
        items(state.menu.days, key = { it.dayIndex }) { day ->
            Card(Modifier.fillMaxWidth().clickable { onOpenRecipe(day.recipe.id) }) {
                Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(DAYS.getOrElse(day.dayIndex) { "Jour ${day.dayIndex + 1}" }, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(day.recipe.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${euros(day.cost.perServing)} / pers. · ${day.recipe.totalMinutes} min" +
                                (day.recipe.region?.let { " · $it" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onSwap(day.dayIndex) }) { Icon(Icons.Filled.SwapHoriz, "Changer ce plat") }
                }
            }
        }
        item {
            Spacer(Modifier.width(8.dp))
            Button(onClick = onNewMenu, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Proposer un autre menu")
            }
        }
    }
}
