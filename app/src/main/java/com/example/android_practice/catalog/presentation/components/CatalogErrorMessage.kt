package com.example.android_practice.catalog.presentation.components

import androidx.annotation.StringRes
import com.example.android_practice.R
import com.example.android_practice.catalog.domain.model.CatalogError

@get:StringRes
internal val CatalogError.messageRes: Int
    get() = when (this) {
        CatalogError.NETWORK -> R.string.error_network
        CatalogError.NOT_FOUND -> R.string.error_not_found
        CatalogError.REMOTE -> R.string.error_remote
        CatalogError.INVALID_DATA -> R.string.error_invalid_data
        CatalogError.STORAGE -> R.string.error_storage
    }
