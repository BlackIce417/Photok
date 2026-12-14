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

package dev.leonlatsch.photok.gallery.tags.domain

import dev.leonlatsch.photok.gallery.tags.domain.model.Tag
import dev.leonlatsch.photok.model.database.entity.Photo
import kotlinx.coroutines.flow.Flow

interface TagRepository {
    fun observeAllTags(): Flow<List<Tag>>
    fun observeTag(uuid: String): Flow<Tag?>
    fun observeTagsForPhoto(photoUuid: String): Flow<List<Tag>>
    fun observeTagsForPhotos(photoUuids: List<String>): Flow<List<Tag>>
    fun observePhotosForTag(tagUuid: String): Flow<List<Photo>>
    fun observePhotoUuidsByTagNameQuery(query: String): Flow<Set<String>>
    fun observePhotoUuidsHavingAllTags(tagUuids: List<String>): Flow<Set<String>>
    suspend fun createOrGetTag(name: String): Result<Tag>
    suspend fun linkPhotos(photoUuids: List<String>, tagUuid: String)
    suspend fun unlinkPhotos(photoUuids: List<String>, tagUuid: String)
    suspend fun unlinkPhoto(photoUuid: String)
    suspend fun renameTag(tagUuid: String, newName: String): Result<Unit>
    suspend fun deleteTag(tagUuid: String)
    suspend fun deleteAll()
}
