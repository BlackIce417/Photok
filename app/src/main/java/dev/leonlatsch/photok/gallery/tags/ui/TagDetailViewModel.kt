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

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.leonlatsch.photok.gallery.components.PhotoTile
import dev.leonlatsch.photok.gallery.tags.domain.TagRepository
import dev.leonlatsch.photok.gallery.ui.navigation.PhotoAction
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = TagDetailViewModel.Factory::class)
class TagDetailViewModel @AssistedInject constructor(
    @Assisted private val tagUuid: String,
    private val tagRepository: TagRepository,
) : ViewModel() {

    private val photosFlow = tagRepository.observePhotosForTag(tagUuid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    val uiState: StateFlow<TagDetailUiState> = combine(
        tagRepository.observeTag(tagUuid),
        photosFlow,
    ) { tag, photos ->
        TagDetailUiState(
            tagUuid = tagUuid,
            tagName = tag?.name.orEmpty(),
            photos = photos.map { photo ->
                PhotoTile(
                    fileName = photo.fileName,
                    type = photo.type,
                    uuid = photo.uuid,
                )
            },
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(),
        TagDetailUiState(tagUuid = tagUuid),
    )

    private val photoActionsChannel = Channel<PhotoAction>(Channel.UNLIMITED)
    val photoActions = photoActionsChannel.receiveAsFlow()

    private val navEventsChannel = Channel<TagDetailNavigationEvent>(Channel.UNLIMITED)
    val navEvents = navEventsChannel.receiveAsFlow()

    fun handleUiEvent(event: TagDetailUiEvent) {
        when (event) {
            is TagDetailUiEvent.OpenPhoto -> {
                photoActionsChannel.trySend(PhotoAction.OpenPhoto(event.item.uuid))
            }
            is TagDetailUiEvent.OnDelete -> onDeleteSelectedItems(event.items)
            is TagDetailUiEvent.OnExport -> onExportSelectedItems(event.items, event.target)
            is TagDetailUiEvent.RemoveTagFromPhotos -> viewModelScope.launch {
                tagRepository.unlinkPhotos(event.items, tagUuid)
            }
            is TagDetailUiEvent.RenameTag -> viewModelScope.launch {
                tagRepository.renameTag(tagUuid, event.newName)
            }
            TagDetailUiEvent.DeleteTag -> viewModelScope.launch {
                tagRepository.deleteTag(tagUuid)
                navEventsChannel.trySend(TagDetailNavigationEvent.Close)
            }
        }
    }

    private fun onExportSelectedItems(selectedItems: List<String>, target: Uri?) {
        target ?: return
        photoActionsChannel.trySend(
            PhotoAction.ExportPhotos(
                photosFlow.value.filter { it.uuid in selectedItems },
                target,
            )
        )
    }

    private fun onDeleteSelectedItems(selectedItems: List<String>) {
        photoActionsChannel.trySend(
            PhotoAction.DeletePhotos(
                photosFlow.value.filter { it.uuid in selectedItems }
            )
        )
    }

    @AssistedFactory
    interface Factory {
        fun create(tagUuid: String): TagDetailViewModel
    }
}
