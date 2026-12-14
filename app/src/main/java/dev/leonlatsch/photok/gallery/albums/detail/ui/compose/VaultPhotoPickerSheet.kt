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

package dev.leonlatsch.photok.gallery.albums.detail.ui.compose

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.leonlatsch.photok.R
import dev.leonlatsch.photok.gallery.components.PhotoTile
import dev.leonlatsch.photok.model.repositories.PhotoRepository
import dev.leonlatsch.photok.sort.domain.SortConfig
import dev.leonlatsch.photok.transcoding.compose.model.EncryptedImageRequestData
import dev.leonlatsch.photok.transcoding.compose.rememberEncryptedImagePainter
import dev.leonlatsch.photok.ui.theme.Dimens
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class VaultPhotoPickerViewModel @Inject constructor(
    photoRepository: PhotoRepository,
) : ViewModel() {

    val allPhotos: StateFlow<List<PhotoTile>> = photoRepository
        .observeAll(SortConfig.Gallery.default)
        .map { photos ->
            photos.map { photo ->
                PhotoTile(
                    fileName = photo.fileName,
                    type = photo.type,
                    uuid = photo.uuid,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultPhotoPickerSheet(
    visible: Boolean,
    excludedPhotoUuids: Set<String>,
    onConfirm: (List<String>) -> Unit,
    onDismissRequest: () -> Unit,
    viewModel: VaultPhotoPickerViewModel = hiltViewModel(),
) {
    if (!visible) return

    val allPhotos by viewModel.allPhotos.collectAsStateWithLifecycle()
    val availablePhotos = remember(allPhotos, excludedPhotoUuids) {
        allPhotos.filter { it.uuid !in excludedPhotoUuids }
    }
    val selectedUuids = remember { mutableStateSetOf<String>() }

    LaunchedEffect(visible) {
        if (visible) {
            selectedUuids.clear()
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = Dimens.spacingMedium),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.spacingLarge, vertical = Dimens.spacingSmall),
            ) {
                Text(
                    text = stringResource(R.string.import_menu_from_vault_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                )

                Button(
                    enabled = selectedUuids.isNotEmpty(),
                    onClick = {
                        val result = selectedUuids.toList()
                        onConfirm(result)
                    },
                ) {
                    Text(
                        text = if (selectedUuids.isEmpty()) {
                            stringResource(R.string.import_menu_from_vault_add)
                        } else {
                            "${stringResource(R.string.import_menu_from_vault_add)} (${selectedUuids.size})"
                        }
                    )
                }
            }

            if (availablePhotos.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = Dimens.spacingLarge),
                ) {
                    Text(
                        text = stringResource(R.string.import_menu_from_vault_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                ) {
                    items(availablePhotos, key = { it.uuid }) { tile ->
                        val isSelected = tile.uuid in selectedUuids
                        VaultPickerTile(
                            tile = tile,
                            selected = isSelected,
                            onClick = {
                                if (isSelected) {
                                    selectedUuids -= tile.uuid
                                } else {
                                    selectedUuids += tile.uuid
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultPickerTile(
    tile: PhotoTile,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val requestData = remember(tile) {
        EncryptedImageRequestData.Thumbnail(
            uuid = tile.uuid,
            type = tile.type,
        )
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .padding(1.dp)
            .clickable(onClick = onClick),
    ) {
        Image(
            painter = rememberEncryptedImagePainter(
                data = requestData,
                placeholderMemoryCacheKey = requestData.memoryCacheKey,
            ),
            contentDescription = tile.fileName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (selected) 8.dp else 0.dp)
                .clip(RoundedCornerShape(if (selected) 10.dp else 0.dp)),
        )

        if (tile.type.isVideo && !selected) {
            Icon(
                painter = painterResource(R.drawable.ic_videocam_filled),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .size(18.dp),
            )
        }

        if (selected) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
