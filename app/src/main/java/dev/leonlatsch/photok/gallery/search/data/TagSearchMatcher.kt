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

package dev.leonlatsch.photok.gallery.search.data

import dev.leonlatsch.photok.gallery.search.domain.SearchFilter
import dev.leonlatsch.photok.gallery.search.domain.SearchMatcher
import dev.leonlatsch.photok.gallery.search.domain.SearchQuery
import dev.leonlatsch.photok.gallery.tags.domain.TagRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

class TagSearchMatcher @Inject constructor(
    private val tagRepository: TagRepository,
) : SearchMatcher {

    override fun observeMatchingPhotoUuids(query: SearchQuery): Flow<Set<String>?> {
        val tagUuids = query.filters
            .filterIsInstance<SearchFilter.TagFilter>()
            .map { it.tagUuid }
            .distinct()
        val trimmedText = query.text.trim()

        if (tagUuids.isEmpty() && trimmedText.isEmpty()) {
            return flowOf(null)
        }

        val bySelectedTagsFlow: Flow<Set<String>?> = if (tagUuids.isNotEmpty()) {
            tagRepository.observePhotoUuidsHavingAllTags(tagUuids)
        } else {
            flowOf(null)
        }

        val byTextFlow: Flow<Set<String>?> = if (trimmedText.isNotEmpty()) {
            tagRepository.observePhotoUuidsByTagNameQuery(trimmedText)
        } else {
            flowOf(null)
        }

        return combine(bySelectedTagsFlow, byTextFlow) { byTags, byText ->
            when {
                byTags != null && byText != null -> byTags.intersect(byText)
                byTags != null -> byTags
                else -> byText
            }
        }
    }
}
