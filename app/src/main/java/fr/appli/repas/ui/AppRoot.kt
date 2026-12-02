package fr.appli.repas.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("menu", "Menu", Icons.Filled.CalendarMonth),
    Tab("recettes", "Recettes", Icons.Filled.MenuBook),
    Tab("promos", "Promos", Icons.Filled.LocalOffer),
    Tab("courses", "Courses", Icons.Filled.ShoppingCart),
    Tab("saison", "Saison", Icons.Filled.Eco),
)

@Composable
fun AppRoot(startTab: String = "menu", vm: AppViewModel = viewModel()) {
    AppTheme {
        val nav = rememberNavController()
        val state by vm.state.collectAsState()
        val backStack by nav.currentBackStackEntryAsState()
        val current = backStack?.destination?.route
        val snackbar = remember { SnackbarHostState() }

        // Demande l'autorisation d'afficher les alertes de promos (Android 13 et plus).
        val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
        LaunchedEffect(Unit) {
            if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        // Choix d'une photo de prospectus (galerie ou appareil photo selon le téléphone).
        val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) vm.readPhoto(uri)
        }

        LaunchedEffect(state.message) {
            state.message?.let {
                snackbar.showSnackbar(it)
                vm.messageShown()
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar {
                    TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = current == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            },
        ) { padding ->
            NavHost(nav, startDestination = if (TABS.any { it.route == startTab }) startTab else "menu", modifier = Modifier.padding(padding)) {
                composable("menu") {
                    MenuScreen(
                        state = state,
                        onNewMenu = vm::newMenu,
                        onSwap = vm::swapDay,
                        onOpenRecipe = { nav.navigate("recette/$it") },
                    )
                }
                composable("recettes") {
                    RecipesScreen(vm.catalog, vm.prices, state.month) { nav.navigate("recette/$it") }
                }
                composable("recette/{id}") { entry ->
                    val recipe = vm.catalog.recipe(entry.arguments?.getString("id").orEmpty())
                    if (recipe != null) {
                        RecipeDetailScreen(vm.catalog, vm.prices, recipe, onBack = { nav.popBackStack() })
                    }
                }
                composable("promos") {
                    PromosScreen(
                        state = state,
                        catalog = vm.catalog,
                        onAdd = vm::addPromo,
                        onDelete = vm::deletePromo,
                        onRefresh = { vm.refreshPromos() },
                        onPickPhoto = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onClosePhoto = vm::closePhoto,
                        guess = vm::guessIngredient,
                    )
                }
                composable("saison") { SeasonScreen(vm.catalog, state.month) }
                composable("courses") {
                    ShoppingScreen(state, onToggle = vm::toggleItem, onClear = vm::clearChecked)
                }
            }
        }
    }
}
