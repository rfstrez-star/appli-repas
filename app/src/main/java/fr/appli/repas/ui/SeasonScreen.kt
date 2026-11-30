package fr.appli.repas.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.appli.repas.core.Aisle
import fr.appli.repas.core.Catalog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeasonScreen(catalog: Catalog, currentMonth: Int) {
    var month by rememberSaveable { mutableIntStateOf(currentMonth) }
    val produce = catalog.seasonalProduce(month)

    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Fruits et légumes de saison", style = MaterialTheme.typography.headlineSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { month = if (month == 1) 12 else month - 1 }) { Icon(Icons.Filled.ChevronLeft, "Mois précédent") }
            Text(monthName(month).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { month = if (month == 12) 1 else month + 1 }) { Icon(Icons.Filled.ChevronRight, "Mois suivant") }
        }
        for (aisle in listOf(Aisle.LEGUMES, Aisle.FRUITS)) {
            val list = produce.filter { it.aisle == aisle }
            Text(aisle.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
            if (list.isEmpty()) {
                Text("Rien de notre liste ce mois-ci.", style = MaterialTheme.typography.bodySmall)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                list.forEach { AssistChip(onClick = {}, label = { Text(it.name) }) }
            }
        }
        val count = catalog.recipes.count { catalog.isInSeason(it, month) && catalog.highlightsSeason(it, month) }
        Text(
            "$count recettes mettent ces produits en valeur.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 16.dp),
        )
        Text(
            "Calendrier établi d'après le calendrier des fruits et légumes de saison de l'ADEME.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
