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

package dev.leonlatsch.photok.gallery.tags.data

import dev.leonlatsch.photok.gallery.tags.domain.TagRepository
import dev.leonlatsch.photok.gallery.tags.domain.model.Tag
import dev.leonlatsch.photok.model.database.dao.TagDao
import dev.leonlatsch.photok.model.database.entity.Photo
import dev.leonlatsch.photok.model.database.entity.TagTable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class TagRepositoryImpl @Inject constructor(
    private val tagDao: TagDao,
) : TagRepository {

    override fun observeAllTags(): Flow<List<Tag>> =
        tagDao.observeAllTagsWithCount().map { list ->
            list.map { item ->
                Tag(
                    uuid = item.tag.uuid,
                    name = item.tag.name,
                    photoCount = item.photoCount,
                    createdAt = item.tag.createdAt,
                )
            }
        }

    override fun observeTag(uuid: String): Flow<Tag?> =
        tagDao.observeTag(uuid).map { table ->
            table?.toDomain()
        }

    override fun observeTagsForPhoto(photoUuid: String): Flow<List<Tag>> =
        tagDao.observeTagsForPhoto(photoUuid).map { list ->
            list.map { it.toDomain() }
        }

    override fun observeTagsForPhotos(photoUuids: List<String>): Flow<List<Tag>> =
        tagDao.observeTagsForPhotos(photoUuids).map { list ->
            list.map { it.toDomain() }
        }

    override fun observePhotosForTag(tagUuid: String): Flow<List<Photo>> =
        tagDao.observePhotosForTag(tagUuid)

    override fun observePhotoUuidsByTagNameQuery(query: String): Flow<Set<String>> =
        tagDao.observePhotoUuidsByTagNameQuery(query).map { it.toSet() }

    override fun observePhotoUuidsHavingAllTags(tagUuids: List<String>): Flow<Set<String>> =
        tagDao.observePhotoUuidsHavingAllTags(tagUuids, tagUuids.size).map { it.toSet() }

    override suspend fun createOrGetTag(name: String): Result<Tag> = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = name.trim()
            require(normalized.isNotEmpty()) { "Tag name cannot be blank" }

            tagDao.getByName(normalized)?.let { return@runCatching it.toDomain() }

            val newTag = TagTable(name = normalized)
            val rowId = tagDao.insert(newTag)
            if (rowId == -1L) {
                requireNotNull(tagDao.getByName(normalized)).toDomain()
            } else {
                newTag.toDomain()
            }
        }
    }

    override suspend fun linkPhotos(photoUuids: List<String>, tagUuid: String) =
        withContext(Dispatchers.IO) {
            if (photoUuids.isEmpty()) return@withContext
            tagDao.link(photoUuids, tagUuid)
        }

    override suspend fun unlinkPhotos(photoUuids: List<String>, tagUuid: String) =
        withContext(Dispatchers.IO) {
            if (photoUuids.isEmpty()) return@withContext
            tagDao.unlink(photoUuids, tagUuid)
        }

    override suspend fun unlinkPhoto(photoUuid: String) = withContext(Dispatchers.IO) {
        tagDao.unlinkPhoto(photoUuid)
    }

    override suspend fun renameTag(tagUuid: String, newName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val normalized = newName.trim()
                require(normalized.isNotEmpty()) { "Tag name cannot be blank" }

                val existing = tagDao.getByName(normalized)
                require(existing == null || existing.uuid == tagUuid) {
                    "Tag with name $normalized already exists"
                }

                tagDao.renameTag(tagUuid, normalized)
            }
        }

    override suspend fun deleteTag(tagUuid: String) = withContext(Dispatchers.IO) {
        tagDao.unlinkAndDeleteTag(tagUuid)
    }

    override suspend fun deleteAll() = withContext(Dispatchers.IO) {
        tagDao.unlinkAll()
        tagDao.deleteAll()
    }

    private fun TagTable.toDomain() = Tag(
        uuid = uuid,
        name = name,
        createdAt = createdAt,
    )
}
