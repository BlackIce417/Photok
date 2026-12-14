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

package dev.leonlatsch.photok.gallery.ui

import android.content.res.Resources
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.leonlatsch.photok.R
import dev.leonlatsch.photok.gallery.albums.domain.AlbumRepository
import dev.leonlatsch.photok.gallery.components.ImportChoice
import dev.leonlatsch.photok.gallery.components.PhotoTile
import dev.leonlatsch.photok.gallery.search.domain.GallerySearchEngine
import dev.leonlatsch.photok.gallery.search.domain.SearchQuery
import dev.leonlatsch.photok.gallery.tags.domain.TagRepository
import dev.leonlatsch.photok.gallery.ui.importing.SharedUrisStore
import dev.leonlatsch.photok.gallery.ui.navigation.GalleryNavigationEvent
import dev.leonlatsch.photok.gallery.ui.navigation.PhotoAction
import dev.leonlatsch.photok.model.repositories.ImportSource
import dev.leonlatsch.photok.model.repositories.PhotoRepository
import dev.leonlatsch.photok.sort.domain.SortConfig
import dev.leonlatsch.photok.sort.domain.SortRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GalleryViewModel @Inject constructor(
    photoRepository: PhotoRepository,
    tagRepository: TagRepository,
    private val searchEngine: GallerySearchEngine,
    private val galleryUiStateFactory: GalleryUiStateFactory,
    private val sortRepository: SortRepository,
) : ViewModel() {

    private val sortFlow = sortRepository.observeSortFor(albumUuid = null, default = SortConfig.Gallery.default)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val photosFlow = sortFlow.flatMapLatest { sort ->
        photoRepository.observeAll(sort)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), listOf())

    private val tagsFlow = tagRepository.observeAllTags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    private val searchQuery = MutableStateFlow(SearchQuery())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val matchingPhotoUuidsFlow = searchQuery.flatMapLatest { query ->
        searchEngine.observeMatchingPhotoUuids(query)
    }

    private val showAlbumSelectionDialog = MutableStateFlow(false)
    private val showTagPickerSheet = MutableStateFlow(false)

    private val dialogStateFlow = combine(
        showAlbumSelectionDialog,
        showTagPickerSheet,
    ) { showAlbum, showTag ->
        showAlbum to showTag
    }

    private val searchStateFlow = combine(
        searchQuery,
        matchingPhotoUuidsFlow,
        tagsFlow,
    ) { query, matchingUuids, tags ->
        Triple(query, matchingUuids, tags)
    }

    val uiState: StateFlow<GalleryUiState> = combine(
        photosFlow,
        searchStateFlow,
        dialogStateFlow,
        sortFlow,
    ) { photos, (query, matchingUuids, tags), (showAlbumSelection, showTagPicker), sort ->
        galleryUiStateFactory.create(
            allPhotos = photos,
            matchingPhotoUuids = matchingUuids,
            allTags = tags,
            searchQuery = query,
            showAlbumSelectionDialog = showAlbumSelection,
            showTagPickerSheet = showTagPicker,
            sort = sort,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), GalleryUiState.Empty)

    private val eventsChannel = Channel<GalleryNavigationEvent>(Channel.UNLIMITED)
    val eventsFlow = eventsChannel.receiveAsFlow()

    private val photoActionsChannel = Channel<PhotoAction>(Channel.UNLIMITED)
    val photoActions = photoActionsChannel.receiveAsFlow()

    fun handleUiEvent(event: GalleryUiEvent) {
        when (event) {
            is GalleryUiEvent.OpenPhoto -> navigateToPhoto(event.item)
            is GalleryUiEvent.OnDelete -> onDeleteSelectedItems(event.items)
            is GalleryUiEvent.OnExport -> onExportSelectedItems(event.items, event.target)
            is GalleryUiEvent.OnAddToAlbum -> showAlbumSelectionDialog.value = true
            GalleryUiEvent.CancelAlbumSelection -> showAlbumSelectionDialog.value = false
            GalleryUiEvent.OnManageTags -> showTagPickerSheet.value = true
            GalleryUiEvent.CancelTagSelection -> showTagPickerSheet.value = false
            is GalleryUiEvent.OnSearchTextChange -> searchQuery.update { it.copy(text = event.text) }
            is GalleryUiEvent.OnAddSearchFilter -> searchQuery.update { current ->
                val updated = if (event.filter in current.filters) {
                    current.filters
                } else {
                    current.filters + event.filter
                }
                current.copy(text = "", filters = updated)
            }
            is GalleryUiEvent.OnRemoveSearchFilter -> searchQuery.update { current ->
                current.copy(filters = current.filters - event.filter)
            }
            GalleryUiEvent.OnClearSearch -> searchQuery.value = SearchQuery()
            is GalleryUiEvent.OnImportChoice -> onImportChoice(event.choice)
            is GalleryUiEvent.SortChanged -> viewModelScope.launch {
                sortRepository.updateSortFor(albumUuid = null, sort = event.sort)
            }
        }
    }

    private fun onImportChoice(choice: ImportChoice) {
        val navEvent = when (choice) {
            ImportChoice.AddFromVault -> return
            is ImportChoice.AddNewFiles -> GalleryNavigationEvent.StartImport(
                fileUris = choice.fileUris,
                importSource = ImportSource.InApp,
            )
            is ImportChoice.RestoreBackup -> GalleryNavigationEvent.StartRestoreBackup(choice.backupUri)
        }

        eventsChannel.trySend(navEvent)
    }

    private fun onExportSelectedItems(selectedItems: List<String>, target: Uri?) {
        target ?: return
        photoActionsChannel.trySend(
            PhotoAction.ExportPhotos(
                photosFlow.value.filter { selectedItems.contains(it.uuid) },
                target,
            )
        )
    }

    private fun onDeleteSelectedItems(selectedItems: List<String>) {
        photoActionsChannel.trySend(
            PhotoAction.DeletePhotos(
                photosFlow.value.filter { selectedItems.contains(it.uuid) }
            )
        )
    }

    private fun navigateToPhoto(item: PhotoTile) {
        photoActionsChannel.trySend(PhotoAction.OpenPhoto(item.uuid))
    }
}

