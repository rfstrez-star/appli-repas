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
import androidx.compose.material.icons.filled.Refresh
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
    onOpenRecipe: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Menu de la semaine", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Un plat par soir, de saison en ${monthName(state.month)}. Chaque plat fait 6 parts : le dîner et la gamelle du lendemain midi.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Coût estimé de la semaine", style = MaterialTheme.typography.labelMedium)
                    Text(euros(state.menu.totalCost), style = MaterialTheme.typography.headlineMedium)
                    val parts = state.menu.days.size * state.servings
                    val perPart = if (parts == 0) 0.0 else state.menu.totalCost / parts
                    Text("$parts parts, soit ${euros(perPart)} la part", style = MaterialTheme.typography.bodySmall)
                    val promoCount = state.menu.days.sumOf { it.cost.promoIngredients.size }
                    if (promoCount > 0) {
                        Text(
                            "$promoCount ingrédient(s) du menu en promo cette semaine",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }
        items(state.menu.days, key = { it.dayIndex }) { day ->
            val today = DAYS.getOrElse(day.dayIndex) { "Jour ${day.dayIndex + 1}" }
            val tomorrow = DAYS.getOrElse((day.dayIndex + 1) % 7) { "" }.lowercase()
            Card(Modifier.fillMaxWidth().clickable { onOpenRecipe(day.recipe.id) }) {
                Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("$today soir · gamelle $tomorrow midi", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(day.recipe.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            listOfNotNull(
                                "${euros(day.cost.perServing)} la part",
                                "${day.recipe.totalMinutes} min",
                                day.recipe.protein?.label,
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (day.cost.promoIngredients.isNotEmpty()) {
                            Text(
                                "En promo : " + day.cost.promoIngredients.joinToString(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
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
