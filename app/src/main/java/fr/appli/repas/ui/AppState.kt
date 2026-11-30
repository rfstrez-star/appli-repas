package fr.appli.repas.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import fr.appli.repas.core.Catalog
import fr.appli.repas.core.MenuDay
import fr.appli.repas.core.Recipe
import fr.appli.repas.core.costOf
import fr.appli.repas.core.MenuPlanner
import fr.appli.repas.core.PriceBook
import fr.appli.repas.core.ShoppingList
import fr.appli.repas.core.ShoppingListBuilder
import fr.appli.repas.core.WeekMenu
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

/** Ce qui est sauvegardé sur le téléphone (en attendant le partage du foyer à l'étape 2). */
@Serializable
data class SavedState(
    val month: Int,
    val servings: Int = 4,
    val recipeIds: List<String> = emptyList(),
    val checkedItems: Set<String> = emptySet(),
    val seed: Long = 0L,
)

data class UiState(
    val month: Int,
    val servings: Int,
    val menu: WeekMenu,
    val shopping: ShoppingList,
    val checkedItems: Set<String>,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    val catalog: Catalog = Catalog.loadDefault()
    val prices = PriceBook(catalog)
    private val planner = MenuPlanner(catalog, prices)
    private val prefs = app.getSharedPreferences("appli_repas", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow(restore())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private fun restore(): UiState {
        val currentMonth = LocalDate.now().monthValue
        val saved = prefs.getString(KEY, null)
            ?.let { runCatching { json.decodeFromString<SavedState>(it) }.getOrNull() }
        if (saved != null && saved.month == currentMonth && saved.recipeIds.isNotEmpty()) {
            val recipes = saved.recipeIds.mapNotNull { catalog.recipe(it) }
            val menu = WeekMenu(
                month = saved.month,
                servings = saved.servings,
                days = recipes.mapIndexed { i, r ->
                    MenuDay(i, r, costOfRecipe(r, saved.servings))
                },
            )
            return build(menu, saved.checkedItems)
        }
        return build(planner.plan(MenuPlanner.Options(month = currentMonth, seed = System.currentTimeMillis())), emptySet())
    }

    private fun costOfRecipe(r: Recipe, servings: Int) = prices.costOf(r, catalog, servings)

    private fun build(menu: WeekMenu, checked: Set<String>): UiState =
        UiState(
            month = menu.month,
            servings = menu.servings,
            menu = menu,
            shopping = ShoppingListBuilder.fromMenu(menu, catalog, prices),
            checkedItems = checked,
        )

    private fun save(s: UiState) {
        val saved = SavedState(s.month, s.servings, s.menu.days.map { it.recipe.id }, s.checkedItems)
        prefs.edit().putString(KEY, json.encodeToString(SavedState.serializer(), saved)).apply()
    }

    private fun set(s: UiState) {
        _state.value = s
        save(s)
    }

    fun newMenu() {
        val s = _state.value
        set(build(planner.plan(MenuPlanner.Options(month = s.month, servings = s.servings, seed = System.nanoTime())), emptySet()))
    }

    fun swapDay(dayIndex: Int) {
        val s = _state.value
        set(build(planner.swap(s.menu, dayIndex, System.nanoTime()), s.checkedItems))
    }

    fun setServings(servings: Int) {
        val s = _state.value
        val n = servings.coerceIn(1, 10)
        val menu = s.menu.copy(
            servings = n,
            days = s.menu.days.map { it.copy(cost = costOfRecipe(it.recipe, n)) },
        )
        set(build(menu, s.checkedItems))
    }

    fun toggleItem(ingredientId: String) {
        val s = _state.value
        val checked = if (ingredientId in s.checkedItems) s.checkedItems - ingredientId else s.checkedItems + ingredientId
        set(s.copy(checkedItems = checked))
    }

    fun clearChecked() = _state.update { it.copy(checkedItems = emptySet()) }.also { save(_state.value) }

    private companion object {
        const val KEY = "state_v1"
    }
}
