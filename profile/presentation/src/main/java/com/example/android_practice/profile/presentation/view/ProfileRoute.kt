package com.example.android_practice.profile.presentation.view

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import com.example.android_practice.profile.presentation.platform.ResumeDocumentOpener

@Composable
internal fun ProfileRoute(entry: NavBackStackEntry, factory: ViewModelProvider.Factory, onEdit: () -> Unit) {
    val vm: ProfileViewModel = viewModel(viewModelStoreOwner = entry, factory = factory)
    val state by vm.uiState.collectAsStateWithLifecycle()
    val resumeState by vm.resumeState.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lifecycleState by lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val documentOpener = remember(context) { ResumeDocumentOpener(context) }
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.openResume() else vm.resumeOpeningFailed(ResumeUiError.STORAGE_PERMISSION)
    }

    LaunchedEffect(resumeState, lifecycleState) {
        if (!lifecycleState.isAtLeast(Lifecycle.State.RESUMED)) return@LaunchedEffect
        val document = vm.takeResumeToOpen() ?: return@LaunchedEffect
        documentOpener.open(document)?.let(vm::resumeOpeningFailed)
    }

    ProfileScreen(
        state,
        onRetry = vm::retry,
        onEdit = onEdit,
        onResume = {
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } else {
                vm.openResume()
            }
        },
        resumeState = resumeState,
        onCancelResume = vm::cancelResume,
    )
}
