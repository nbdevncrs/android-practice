package com.example.android_practice.favorites.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry

@Composable
internal fun FavoritesRoute(
    entry: NavBackStackEntry,
    factory: ViewModelProvider.Factory,
    onPokemonClick: (Int) -> Unit,
) {
    val vm: FavoritesViewModel = viewModel(viewModelStoreOwner = entry, factory = factory)
    val state by vm.uiState.collectAsStateWithLifecycle()
    FavoritesScreen(state, onRetry = vm::retry, onPokemonClick = onPokemonClick)
}
