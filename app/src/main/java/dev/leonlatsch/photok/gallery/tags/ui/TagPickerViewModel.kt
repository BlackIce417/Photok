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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.leonlatsch.photok.gallery.tags.domain.TagRepository
import dev.leonlatsch.photok.gallery.tags.domain.model.Tag
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TagPickerUiState(
    val attachedTags: List<Tag> = emptyList(),
    val suggestions: List<Tag> = emptyList(),
    val query: String = "",
    val canCreateNew: Boolean = false,
)

@HiltViewModel
class TagPickerViewModel @Inject constructor(
    private val tagRepository: TagRepository,
) : ViewModel() {

    private val targetPhotoUuids = MutableStateFlow<List<String>>(emptyList())
    private val query = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    private val attachedTagsFlow = targetPhotoUuids.flatMapLatest { uuids ->
        when {
            uuids.isEmpty() -> flowOf(emptyList())
            uuids.size == 1 -> tagRepository.observeTagsForPhoto(uuids.first())
            else -> tagRepository.observeTagsForPhotos(uuids)
        }
    }

    val uiState: StateFlow<TagPickerUiState> = combine(
        tagRepository.observeAllTags(),
        attachedTagsFlow,
        query,
    ) { allTags, attachedTags, currentQuery ->
        val trimmed = currentQuery.trim()
        val attachedIds = attachedTags.map { it.uuid }.toSet()

        val suggestions = if (trimmed.isEmpty()) {
            emptyList()
        } else {
            allTags.filter { tag ->
                tag.uuid !in attachedIds && tag.name.contains(trimmed, ignoreCase = true)
            }
        }

        val exactMatchExists = trimmed.isNotEmpty() &&
            allTags.any { it.name.equals(trimmed, ignoreCase = true) }

        TagPickerUiState(
            attachedTags = attachedTags,
            suggestions = suggestions,
            query = currentQuery,
            canCreateNew = trimmed.isNotEmpty() && !exactMatchExists,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), TagPickerUiState())

    fun setTargetPhotos(photoUuids: List<String>) {
        if (targetPhotoUuids.value != photoUuids) {
            targetPhotoUuids.value = photoUuids
            query.value = ""
        }
    }

    fun onQueryChange(newQuery: String) {
        query.value = newQuery
    }

    fun createAndAttachFromQuery() {
        val name = query.value.trim()
        val uuids = targetPhotoUuids.value
        if (name.isEmpty() || uuids.isEmpty()) return

        viewModelScope.launch {
            tagRepository.createOrGetTag(name).onSuccess { tag ->
                tagRepository.linkPhotos(uuids, tag.uuid)
                query.value = ""
            }
        }
    }

    fun attachTag(tag: Tag) {
        val uuids = targetPhotoUuids.value
        if (uuids.isEmpty()) return

        viewModelScope.launch {
            tagRepository.linkPhotos(uuids, tag.uuid)
            query.value = ""
        }
    }

    fun removeTag(tag: Tag) {
        val uuids = targetPhotoUuids.value
        if (uuids.isEmpty()) return

        viewModelScope.launch {
            tagRepository.unlinkPhotos(uuids, tag.uuid)
        }
    }
}
