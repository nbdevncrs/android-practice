package com.example.android_practice.catalog.presentation.filters

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry

@Composable
internal fun FiltersRoute(
    entry: NavBackStackEntry,
    factory: ViewModelProvider.Factory,
    onBack: () -> Unit,
    onApplied: () -> Unit,
) {
    val vm: FiltersViewModel = viewModel(viewModelStoreOwner = entry, factory = factory)
    val state by vm.uiState.collectAsStateWithLifecycle()
    val hasAppliedFilters by vm.hasAppliedFilters.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onApplied()
    }

    FiltersScreen(
        state = state,
        hasAppliedFilters = hasAppliedFilters,
        onBack = onBack,
        onNameChange = vm::setNameQuery,
        onTypeChange = vm::setType,
        onReset = vm::reset,
        onApply = vm::apply,
        onRetryLoading = vm::retryLoading,
    )
}
