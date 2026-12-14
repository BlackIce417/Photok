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

import dev.leonlatsch.photok.gallery.components.PhotoTile
import dev.leonlatsch.photok.gallery.search.domain.SearchFilter
import dev.leonlatsch.photok.gallery.search.domain.SearchQuery
import dev.leonlatsch.photok.gallery.tags.domain.model.Tag
import dev.leonlatsch.photok.model.database.entity.Photo
import dev.leonlatsch.photok.sort.domain.Sort
import javax.inject.Inject

class GalleryUiStateFactory @Inject constructor() {
    fun create(
        allPhotos: List<Photo>,
        matchingPhotoUuids: Set<String>?,
        allTags: List<Tag>,
        searchQuery: SearchQuery,
        showAlbumSelectionDialog: Boolean,
        showTagPickerSheet: Boolean,
        sort: Sort,
    ): GalleryUiState {
        if (allPhotos.isEmpty()) {
            return GalleryUiState.Empty
        }

        val visiblePhotos = if (matchingPhotoUuids == null) {
            allPhotos
        } else {
            allPhotos.filter { it.uuid in matchingPhotoUuids }
        }

        val selectedTagUuids = searchQuery.filters
            .filterIsInstance<SearchFilter.TagFilter>()
            .map { it.tagUuid }
            .toSet()

        val trimmedText = searchQuery.text.trim()
        val suggestions = if (trimmedText.isEmpty()) {
            emptyList()
        } else {
            allTags.filter { tag ->
                tag.uuid !in selectedTagUuids && tag.name.contains(trimmedText, ignoreCase = true)
            }
        }

        return GalleryUiState.Content(
            photos = visiblePhotos.map {
                PhotoTile(
                    fileName = it.fileName,
                    type = it.type,
                    uuid = it.uuid,
                )
            },
            searchQuery = searchQuery,
            tagSuggestions = suggestions,
            showAlbumSelectionDialog = showAlbumSelectionDialog,
            showTagPickerSheet = showTagPickerSheet,
            sort = sort,
        )
    }
}