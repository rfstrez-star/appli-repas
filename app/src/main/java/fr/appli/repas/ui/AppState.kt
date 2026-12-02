package fr.appli.repas.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.appli.repas.core.Catalog
import fr.appli.repas.core.MenuDay
import fr.appli.repas.core.MenuPlanner
import fr.appli.repas.core.PriceBook
import fr.appli.repas.core.Promotion
import fr.appli.repas.core.PromotionMatcher
import fr.appli.repas.core.Recipe
import fr.appli.repas.core.ShoppingList
import fr.appli.repas.core.ShoppingListBuilder
import fr.appli.repas.core.Stores
import fr.appli.repas.core.WeekMenu
import fr.appli.repas.core.costOf
import fr.appli.repas.data.DetectedOffer
import fr.appli.repas.data.PromoRepository
import fr.appli.repas.data.ProspectusReader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.UUID

/** Ce qui est sauvegardé sur le téléphone (en attendant le partage du foyer). */
@Serializable
data class SavedState(
    val month: Int,
    val recipeIds: List<String> = emptyList(),
    val checkedItems: Set<String> = emptySet(),
)

data class UiState(
    val month: Int,
    val servings: Int,
    val menu: WeekMenu,
    val shopping: ShoppingList,
    val checkedItems: Set<String>,
    val promos: List<Promotion> = emptyList(),
    val photoOffers: List<DetectedOffer>? = null,
    val photoBusy: Boolean = false,
    val message: String? = null,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    val catalog: Catalog = Catalog.loadDefault()
    private val promoRepo = PromoRepository(app)
    private val prefs = app.getSharedPreferences("appli_repas", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    /** Prix à jour : prix de référence, remplacés par la meilleure promo active. */
    var prices: PriceBook = pricesWithPromos()
        private set

    private val _state = MutableStateFlow(restore())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            if (promoRepo.refreshRemote() != null) recompute()
        }
    }

    private fun pricesWithPromos(): PriceBook =
        PriceBook(catalog).withOverrides(PromotionMatcher.bestQuotes(promoRepo.all(), Stores.DEFAULT, LocalDate.now()))

    private fun planner() = MenuPlanner(catalog, prices)

    private fun restore(): UiState {
        val currentMonth = LocalDate.now().monthValue
        val saved = prefs.getString(KEY, null)
            ?.let { runCatching { json.decodeFromString(SavedState.serializer(), it) }.getOrNull() }
        if (saved != null && saved.month == currentMonth) {
            val recipes = saved.recipeIds.mapNotNull { catalog.recipe(it) }
            if (recipes.size == saved.recipeIds.size && recipes.isNotEmpty()) {
                return build(menuOf(currentMonth, recipes), saved.checkedItems)
            }
        }
        return build(planner().plan(MenuPlanner.Options(month = currentMonth, seed = System.currentTimeMillis())), emptySet())
    }

    private fun menuOf(month: Int, recipes: List<Recipe>) =
        WeekMenu(month, SERVINGS, recipes.mapIndexed { i, r -> MenuDay(i, r, prices.costOf(r, catalog, SERVINGS)) })

    private fun build(menu: WeekMenu, checked: Set<String>, previous: UiState? = null): UiState =
        UiState(
            month = menu.month,
            servings = SERVINGS,
            menu = menu,
            shopping = ShoppingListBuilder.fromMenu(menu, catalog, prices),
            checkedItems = checked,
            promos = promoRepo.all().sortedBy { it.endDate },
            photoOffers = previous?.photoOffers,
            photoBusy = previous?.photoBusy ?: false,
        )

    /** Recalcule les prix (après un changement de promos) sans changer le menu. */
    private fun recompute() {
        prices = pricesWithPromos()
        val s = _state.value
        set(build(menuOf(s.month, s.menu.days.map { it.recipe }), s.checkedItems, s))
    }

    private fun set(s: UiState) {
        _state.value = s
        val saved = SavedState(s.month, s.menu.days.map { it.recipe.id }, s.checkedItems)
        prefs.edit().putString(KEY, json.encodeToString(SavedState.serializer(), saved)).apply()
    }

    fun newMenu() {
        val s = _state.value
        set(build(planner().plan(MenuPlanner.Options(month = s.month, seed = System.nanoTime())), emptySet(), s))
    }

    fun swapDay(dayIndex: Int) {
        val s = _state.value
        set(build(planner().swap(s.menu, dayIndex, System.nanoTime()), s.checkedItems, s))
    }

    fun toggleItem(ingredientId: String) {
        val s = _state.value
        val checked = if (ingredientId in s.checkedItems) s.checkedItems - ingredientId else s.checkedItems + ingredientId
        set(s.copy(checkedItems = checked))
    }

    fun clearChecked() = set(_state.value.copy(checkedItems = emptySet()))

    // --- Promotions ---

    fun addPromo(storeId: String, label: String, ingredientId: String?, unitPrice: Double?, offer: String?, endDate: LocalDate, source: Promotion.Source) {
        promoRepo.add(
            Promotion(
                id = UUID.randomUUID().toString(),
                storeId = storeId,
                label = label.trim(),
                ingredientId = ingredientId,
                unitPrice = unitPrice,
                offer = offer?.takeIf { it.isNotBlank() },
                startDate = LocalDate.now().toString(),
                endDate = endDate.toString(),
                source = source,
            ),
        )
        recompute()
    }

    fun deletePromo(id: String) {
        promoRepo.delete(id)
        recompute()
    }

    fun refreshPromos() = viewModelScope.launch {
        val result = promoRepo.refreshRemote()
        recompute()
        _state.value = _state.value.copy(
            message = if (result == null) "Pas encore de relevé automatique disponible." else "${result.size} promos relevées automatiquement.",
        )
    }

    fun readPhoto(uri: Uri) = viewModelScope.launch {
        _state.value = _state.value.copy(photoBusy = true, photoOffers = null)
        val offers = runCatching { ProspectusReader.read(getApplication(), uri) }.getOrElse { emptyList() }
        _state.value = _state.value.copy(
            photoBusy = false,
            photoOffers = offers,
            message = if (offers.isEmpty()) "Aucun prix lisible sur la photo. Essayez plus près, bien à plat et éclairé." else null,
        )
    }

    fun closePhoto() {
        _state.value = _state.value.copy(photoOffers = null)
    }

    fun messageShown() {
        _state.value = _state.value.copy(message = null)
    }

    fun guessIngredient(label: String) = PromotionMatcher.guessIngredient(label, catalog)

    private companion object {
        const val KEY = "state_v2"
        const val SERVINGS = 6
    }
}
