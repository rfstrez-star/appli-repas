package fr.appli.repas.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.appli.repas.core.Catalog
import fr.appli.repas.core.Ingredient
import fr.appli.repas.core.Measure
import fr.appli.repas.core.Promotion
import fr.appli.repas.core.PromotionMatcher
import fr.appli.repas.core.Store
import fr.appli.repas.core.Stores
import fr.appli.repas.data.DetectedOffer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRANCE)

fun storeName(id: String): String =
    Stores.DEFAULT.firstOrNull { it.id == id }?.let { "${it.name} ${it.town}" } ?: id

@Composable
fun PromosScreen(
    state: UiState,
    catalog: Catalog,
    onAdd: (storeId: String, label: String, ingredientId: String?, unitPrice: Double?, offer: String?, end: LocalDate, source: Promotion.Source) -> Unit,
    onDelete: (String) -> Unit,
    onRefresh: () -> Unit,
    onPickPhoto: () -> Unit,
    onClosePhoto: () -> Unit,
    guess: (String) -> Ingredient?,
) {
    val today = LocalDate.now()
    val relevant = PromotionMatcher.relevant(state.promos, catalog, today)
    val relevantIds = relevant.map { it.first.id }.toSet()
    val others = state.promos.filter { it.isActive(today) && it.id !in relevantIds }
    var showAdd by remember { mutableStateOf(false) }
    val uri = LocalUriHandler.current

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Promos autour de Têche", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, "Mettre à jour") }
            }
            Text(
                "Les promos qui touchent vos recettes font baisser le coût du menu. Vous êtes prévenu chaque jour des nouvelles promos utiles et de celles qui se terminent.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPickPhoto, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.PhotoCamera, null); Spacer(Modifier.width(6.dp)); Text("Lire une photo")
                }
                OutlinedButton(onClick = { showAdd = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("Saisir")
                }
            }
            Text(
                "Prenez le prospectus en photo avec l'appareil photo, bien à plat, puis choisissez la photo ici. La lecture se fait sur le téléphone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (state.photoBusy) {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.width(20.dp)); Spacer(Modifier.width(8.dp)); Text("Lecture de la photo...")
                }
            }
        }

        item { Title("À ne pas rater (${relevant.size})") }
        if (relevant.isEmpty()) {
            item { Text("Aucune promo enregistrée qui concerne vos recettes. Prenez en photo le prospectus de votre magasin, ou saisissez une promo vue en rayon.", style = MaterialTheme.typography.bodyMedium) }
        }
        items(relevant, key = { it.first.id }) { (promo, recipes) ->
            PromoCard(promo, catalog, today, recipes.map { it.name }, onDelete)
        }

        if (others.isNotEmpty()) {
            item { Title("Autres promos") }
            items(others, key = { it.id }) { PromoCard(it, catalog, today, emptyList(), onDelete) }
        }

        item { Title("Prospectus des magasins") }
        items(Stores.DEFAULT, key = { it.id }) { store -> StoreRow(store) { uri.openUri(store.promoUrl) } }
        item {
            Text("Tous les prospectus par ville", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
            Stores.CATALOGUES_BY_TOWN.forEach { (town, url) ->
                TextButton(onClick = { uri.openUri(url) }) { Icon(Icons.Filled.OpenInBrowser, null); Spacer(Modifier.width(6.dp)); Text(town) }
            }
        }
    }

    if (showAdd) {
        AddPromoDialog(
            guess = guess,
            onDismiss = { showAdd = false },
            onConfirm = { store, label, ing, price, offer, end ->
                onAdd(store, label, ing, price, offer, end, Promotion.Source.MANUEL)
                showAdd = false
            },
        )
    }
    state.photoOffers?.takeIf { it.isNotEmpty() }?.let { offers ->
        PhotoOffersDialog(
            offers = offers,
            guess = guess,
            onDismiss = onClosePhoto,
            onConfirm = { store, selected, end ->
                selected.forEach { o ->
                    val ing = guess(o.label)
                    onAdd(store, o.label, ing?.id, unitPriceFor(ing, o), null, end, Promotion.Source.PHOTO)
                }
                onClosePhoto()
            },
        )
    }
}

/** Un prix « au kg » s'applique tel quel aux ingrédients vendus au kg ; sinon on ne devine pas. */
private fun unitPriceFor(ing: Ingredient?, offer: DetectedOffer): Double? = when {
    ing == null -> null
    ing.unit == Measure.KG && offer.perKg -> offer.price
    ing.unit == Measure.PIECE && !offer.perKg -> offer.price
    else -> null
}

@Composable
private fun Title(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 12.dp))
}

@Composable
private fun PromoCard(promo: Promotion, catalog: Catalog, today: LocalDate, recipes: List<String>, onDelete: (String) -> Unit) {
    val left = promo.daysLeft(today)
    val urgent = left <= 1
    Card(
        Modifier.fillMaxWidth(),
        colors = if (urgent) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer) else CardDefaults.cardColors(),
    ) {
        Row(Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp)) {
            Column(Modifier.weight(1f)) {
                Text(promo.label, style = MaterialTheme.typography.titleSmall)
                val ing = promo.ingredientId?.let { catalog.ingredients[it] }
                val price = promo.unitPrice?.let { p -> euros(p) + (ing?.let { " / ${it.unit.label}" } ?: "") }
                Text(listOfNotNull(storeName(promo.storeId), price, promo.offer).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                Text(
                    when {
                        left < 0 -> "Terminée"
                        left == 0L -> "Dernier jour aujourd'hui"
                        left == 1L -> "Se termine demain"
                        else -> "Jusqu'au ${LocalDate.parse(promo.endDate).format(DATE)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (recipes.isNotEmpty()) {
                    Text(
                        "Pour : " + recipes.take(3).joinToString() + if (recipes.size > 3) " et ${recipes.size - 3} autres" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (promo.source != Promotion.Source.AUTOMATIQUE) {
                IconButton(onClick = { onDelete(promo.id) }) { Icon(Icons.Filled.Delete, "Supprimer") }
            }
        }
    }
}

@Composable
private fun StoreRow(store: Store, onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("${store.name} · ${store.town}", Modifier.weight(1f))
        Icon(Icons.Filled.OpenInBrowser, "Ouvrir le site")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorePicker(selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Stores.DEFAULT.forEach { s ->
            FilterChip(selected = selected == s.id, onClick = { onSelect(s.id) }, label = { Text("${s.name} ${s.town}") })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationPicker(days: Int, onSelect: (Int) -> Unit) {
    Text("Valable encore", style = MaterialTheme.typography.labelMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(1 to "1 jour", 3 to "3 jours", 7 to "1 semaine", 14 to "2 semaines").forEach { (d, label) ->
            FilterChip(selected = days == d, onClick = { onSelect(d) }, label = { Text(label) })
        }
    }
}

@Composable
private fun AddPromoDialog(
    guess: (String) -> Ingredient?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String?, Double?, String?, LocalDate) -> Unit,
) {
    var store by remember { mutableStateOf(Stores.DEFAULT.first().id) }
    var label by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var offer by remember { mutableStateOf("") }
    var days by remember { mutableStateOf(7) }
    val ing = if (label.length >= 3) guess(label) else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Saisir une promo") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StorePicker(store) { store = it }
                OutlinedTextField(label, { label = it }, label = { Text("Produit (ex. : lardons fumés)") }, singleLine = true)
                Text(
                    ing?.let { "Reconnu : ${it.name} (prix en € / ${it.unit.label})" } ?: "Produit non reconnu dans les recettes",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (ing != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    price, { price = it },
                    label = { Text(ing?.let { "Prix promo en € / ${it.unit.label}" } ?: "Prix promo (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                OutlinedTextField(offer, { offer = it }, label = { Text("Offre (ex. : -30 %, 2e à -50 %)") }, singleLine = true)
                DurationPicker(days) { days = it }
            }
        },
        confirmButton = {
            TextButton(
                enabled = label.isNotBlank(),
                onClick = { onConfirm(store, label, ing?.id, price.replace(',', '.').toDoubleOrNull(), offer, LocalDate.now().plusDays(days.toLong())) },
            ) { Text("Ajouter") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

@Composable
private fun PhotoOffersDialog(
    offers: List<DetectedOffer>,
    guess: (String) -> Ingredient?,
    onDismiss: () -> Unit,
    onConfirm: (String, List<DetectedOffer>, LocalDate) -> Unit,
) {
    var store by remember { mutableStateOf(Stores.DEFAULT.first().id) }
    var days by remember { mutableStateOf(7) }
    // Par défaut, on coche les offres qui correspondent à un ingrédient des recettes.
    val selected = remember { mutableStateListOf<DetectedOffer>().apply { addAll(offers.filter { guess(it.label) != null }) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Promos lues sur la photo") },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Magasin", style = MaterialTheme.typography.labelMedium)
                StorePicker(store) { store = it }
                DurationPicker(days) { days = it }
                Text("Cochez les promos à garder :", style = MaterialTheme.typography.labelMedium)
                offers.forEach { o ->
                    val ing = guess(o.label)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable {
                        if (o in selected) selected.remove(o) else selected.add(o)
                    }) {
                        Checkbox(checked = o in selected, onCheckedChange = { if (it) selected.add(o) else selected.remove(o) })
                        Column {
                            Text("${o.label} · ${euros(o.price)}" + if (o.perKg) " le kg" else "")
                            Text(
                                ing?.let { "→ ${it.name}" } ?: "non utilisé dans les recettes",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ing != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = selected.isNotEmpty(), onClick = { onConfirm(store, selected.toList(), LocalDate.now().plusDays(days.toLong())) }) {
                Text("Ajouter ${selected.size}")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}
