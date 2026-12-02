package fr.appli.repas.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import fr.appli.repas.core.ShoppingLine

@Composable
fun ShoppingScreen(state: UiState, onToggle: (String) -> Unit, onClear: () -> Unit) {
    val list = state.shopping
    LazyColumn(contentPadding = PaddingValues(16.dp)) {
        item {
            Text("Liste de courses", style = MaterialTheme.typography.headlineSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Pour le menu de la semaine · environ ${euros(list.totalCost)}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                if (state.checkedItems.isNotEmpty()) TextButton(onClick = onClear) { Text("Tout décocher") }
            }
        }
        list.byAisle.forEach { (aisle, lines) ->
            item(key = aisle.name) {
                Text(
                    aisle.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                )
            }
            items(lines, key = { it.ingredient.id }) { line -> Line(line, line.ingredient.id in state.checkedItems, onToggle) }
        }
        if (list.staples.isNotEmpty()) {
            item(key = "placard") {
                Text(
                    "À vérifier dans le placard",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                )
            }
            items(list.staples, key = { it.ingredient.id }) { line -> Line(line, line.ingredient.id in state.checkedItems, onToggle, showPrice = false) }
        }
    }
}

@Composable
private fun Line(line: ShoppingLine, checked: Boolean, onToggle: (String) -> Unit, showPrice: Boolean = true) {
    val deco = if (checked) TextDecoration.LineThrough else null
    Row(
        Modifier.fillMaxWidth().clickable { onToggle(line.ingredient.id) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle(line.ingredient.id) })
        Text(line.ingredient.name, Modifier.weight(1f), textDecoration = deco)
        if (line.ingredient.unit != fr.appli.repas.core.Measure.PIECE || line.quantity >= 1.0 || !line.ingredient.staple) {
            Text(line.displayQuantity, Modifier.padding(horizontal = 8.dp), textDecoration = deco)
        }
        if (showPrice) {
            Column(horizontalAlignment = Alignment.End) {
                Text(euros(line.estimatedCost), color = MaterialTheme.colorScheme.onSurfaceVariant, textDecoration = deco)
                if (line.quote.promo) {
                    Text("Promo ${line.quote.store ?: ""}".trim(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}
