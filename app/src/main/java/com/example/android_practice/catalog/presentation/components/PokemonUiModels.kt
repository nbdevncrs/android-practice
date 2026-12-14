package com.example.android_practice.catalog.presentation.components

import com.example.android_practice.catalog.domain.model.PokemonDetails
import com.example.android_practice.catalog.domain.model.PokemonStats
import com.example.android_practice.catalog.domain.model.PokemonSummary
import java.util.Locale

internal data class PokemonCardUiModel(
    val id: Int,
    val name: String,
    val typesLabel: String,
    val imageUrl: String?,
    val localImagePath: String?,
)

internal data class PokemonAbilityUiModel(val name: String, val isHidden: Boolean)

internal data class PokemonDetailsUiModel(
    val header: PokemonCardUiModel,
    val heightMeters: String,
    val weightKilograms: String,
    val abilities: List<PokemonAbilityUiModel>,
    val stats: PokemonStats,
)

internal fun PokemonSummary.toCardUiModel() =
    pokemonCardUiModel(id, name, types, imageUrl, localImagePath)

internal fun PokemonDetails.toDetailsUiModel() = PokemonDetailsUiModel(
    header = pokemonCardUiModel(id, name, types, imageUrl, localImagePath),
    heightMeters = String.format(Locale.US, "%.1f", heightDecimeters / 10.0),
    weightKilograms = String.format(Locale.US, "%.1f", weightHectograms / 10.0),
    abilities = abilities.map { PokemonAbilityUiModel(it.name.displayName(), it.isHidden) },
    stats = stats,
)

private fun pokemonCardUiModel(
    id: Int,
    name: String,
    types: List<String>,
    imageUrl: String?,
    localImagePath: String?,
) = PokemonCardUiModel(
    id = id,
    name = name.displayName(),
    typesLabel = types.joinToString(" · ") { it.displayName() },
    imageUrl = imageUrl,
    localImagePath = localImagePath,
)
