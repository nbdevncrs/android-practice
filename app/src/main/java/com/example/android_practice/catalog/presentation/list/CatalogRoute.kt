package com.example.android_practice.catalog.presentation.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import com.example.android_practice.catalog.presentation.filters.FilterBadgeCache

internal const val FILTERS_APPLIED = "filtersApplied"

@Composable
internal fun CatalogRoute(
    entry: NavBackStackEntry,
    factory: ViewModelProvider.Factory,
    filterBadgeCache: FilterBadgeCache,
    onFiltersClick: () -> Unit,
    onPokemonClick: (Int) -> Unit,
) {
    val vm: CatalogViewModel = viewModel(viewModelStoreOwner = entry, factory = factory)
    val state by vm.uiState.collectAsStateWithLifecycle()
    val hasActiveFilters by filterBadgeCache.isActive.collectAsStateWithLifecycle()
    val filtersApplied by entry.savedStateHandle
        .getStateFlow(FILTERS_APPLIED, false).collectAsStateWithLifecycle()

    LaunchedEffect(filtersApplied) {
        if (filtersApplied) {
            vm.reloadFilters()
            entry.savedStateHandle[FILTERS_APPLIED] = false
        }
    }

    CatalogScreen(
        uiState = state,
        hasActiveFilters = hasActiveFilters,
        onFiltersClick = onFiltersClick,
        onRefresh = vm::refresh,
        onRetry = vm::retry,
        onPokemonClick = onPokemonClick,
    )
}
