package com.example.android_practice.profile.presentation.edit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.android_practice.profile.presentation.R

@Composable
internal fun PhotoSourceDialog(
    onDismissRequest: () -> Unit,
    onGallery: () -> Unit,
    onCamera: () -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(shape = MaterialTheme.shapes.extraLarge) {
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Text(
                    text = stringResource(R.string.profile_choose_photo),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.titleLarge,
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.profile_gallery)) },
                    modifier = Modifier.clickable(role = Role.Button, onClick = onGallery),
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.profile_camera)) },
                    modifier = Modifier.clickable(role = Role.Button, onClick = onCamera),
                )
            }
        }
    }
}
