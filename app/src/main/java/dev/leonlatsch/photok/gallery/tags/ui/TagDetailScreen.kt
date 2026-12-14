/*
 *   Copyright 2020–2026 Leon Latsch
 *
 *   Licensed under the Apache License, Version 2.0 (the "License");
 *   you may not use this file except in compliance with the License.
 *   You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *   Unless required by applicable law or agreed to in writing, software
 *   distributed under the License is distributed on an "AS IS" BASIS,
 *   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *   See the License for the specific language governing permissions and
 *   limitations under the License.
 */

package dev.leonlatsch.photok.gallery.tags.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.leonlatsch.photok.R
import dev.leonlatsch.photok.gallery.components.MultiSelectionBackHandler
import dev.leonlatsch.photok.gallery.components.PhotoGallery
import dev.leonlatsch.photok.gallery.components.rememberMultiSelectionState
import dev.leonlatsch.photok.gallery.ui.navigation.PhotoActionsNavigator
import dev.leonlatsch.photok.main.ui.navigation.LocalMainMenuPadding
import dev.leonlatsch.photok.navigation.LocalNavigator
import dev.leonlatsch.photok.ui.ObserveAsEvents
import dev.leonlatsch.photok.ui.components.ConfirmationDialog
import dev.leonlatsch.photok.ui.components.RoundedDropdownMenu

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagDetailScreen(tagUuid: String) {
    val viewModel = hiltViewModel<TagDetailViewModel, TagDetailViewModel.Factory>(
        creationCallback = { factory -> factory.create(tagUuid) }
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val fragmentActivity = LocalActivity.current as? FragmentActivity

    ObserveAsEvents(viewModel.photoActions) { action ->
        fragmentActivity ?: return@ObserveAsEvents
        PhotoActionsNavigator.navigate(action, fragmentActivity, navigator)
    }

    ObserveAsEvents(viewModel.navEvents) { event ->
        when (event) {
            TagDetailNavigationEvent.Close -> navigator.goBack()
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val multiSelectionState = rememberMultiSelectionState(
        items = uiState.photos.map { it.uuid }
    )
    MultiSelectionBackHandler(multiSelectionState)

    var showMore by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showTagPicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_label),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(uiState.tagName)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = navigator::goBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_back),
                            contentDescription = stringResource(R.string.process_close),
                        )
                    }
                },
                windowInsets = WindowInsets.statusBars,
                scrollBehavior = scrollBehavior,
                actions = {
                    AnimatedVisibility(
                        visible = multiSelectionState.isActive.value.not(),
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Box {
                            IconButton(onClick = { showMore = true }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_more_vert),
                                    contentDescription = stringResource(R.string.common_more),
                                )
                            }

                            RoundedDropdownMenu(
                                expanded = showMore,
                                onDismissRequest = { showMore = false },
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_edit),
                                            contentDescription = null,
                                        )
                                    },
                                    text = { Text(stringResource(R.string.tags_rename)) },
                                    onClick = {
                                        showMore = false
                                        showRenameDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_delete),
                                            contentDescription = null,
                                        )
                                    },
                                    text = { Text(stringResource(R.string.tags_delete)) },
                                    onClick = {
                                        showMore = false
                                        showDeleteConfirm = true
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { contentPadding ->
        val topModifier = Modifier.padding(top = contentPadding.calculateTopPadding())
        val mainMenuPadding = LocalMainMenuPadding.current

        if (uiState.photos.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = topModifier
                    .padding(mainMenuPadding)
                    .fillMaxSize(),
            ) {
                Text(
                    text = stringResource(R.string.tags_detail_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        } else {
            PhotoGallery(
                photos = uiState.photos,
                albumName = uiState.tagName,
                multiSelectionState = multiSelectionState,
                onOpenPhoto = { viewModel.handleUiEvent(TagDetailUiEvent.OpenPhoto(it)) },
                onExport = { targetUri ->
                    viewModel.handleUiEvent(
                        TagDetailUiEvent.OnExport(
                            multiSelectionState.selectedItems.value.toList(),
                            targetUri,
                        )
                    )
                },
                onDelete = {
                    viewModel.handleUiEvent(
                        TagDetailUiEvent.OnDelete(
                            multiSelectionState.selectedItems.value.toList(),
                        )
                    )
                },
                onImportChoice = {},
                showImportButton = false,
                contentPadding = mainMenuPadding,
                modifier = topModifier.fillMaxSize(),
                additionalMultiSelectionActions = {
                    HorizontalDivider()
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_label),
                                contentDescription = null,
                            )
                        },
                        text = { Text(stringResource(R.string.tags_manage_title)) },
                        onClick = {
                            showTagPicker = true
                            multiSelectionState.dismissMore()
                        },
                    )
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = null,
                            )
                        },
                        text = { Text(stringResource(R.string.tags_remove_from_selected)) },
                        onClick = {
                            viewModel.handleUiEvent(
                                TagDetailUiEvent.RemoveTagFromPhotos(
                                    multiSelectionState.selectedItems.value.toList()
                                )
                            )
                            multiSelectionState.cancelSelection()
                        },
                    )
                },
            )
        }
    }

    TagPickerSheet(
        visible = showTagPicker,
        selectedPhotoIds = multiSelectionState.selectedItems.value.toList(),
        onDismissRequest = {
            showTagPicker = false
            multiSelectionState.cancelSelection()
        },
    )

    if (showRenameDialog) {
        var newName by remember(uiState.tagName) { mutableStateOf(uiState.tagName) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(stringResource(R.string.tags_rename)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.tags_input_hint)) },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        viewModel.handleUiEvent(TagDetailUiEvent.RenameTag(newName))
                        showRenameDialog = false
                    },
                ) {
                    Text(stringResource(R.string.common_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    ConfirmationDialog(
        show = showDeleteConfirm,
        onDismissRequest = { showDeleteConfirm = false },
        text = stringResource(R.string.tags_delete_confirmation, uiState.tagName),
        onConfirm = { viewModel.handleUiEvent(TagDetailUiEvent.DeleteTag) },
    )
}
