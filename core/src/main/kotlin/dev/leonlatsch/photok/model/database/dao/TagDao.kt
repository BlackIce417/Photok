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

package dev.leonlatsch.photok.model.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import dev.leonlatsch.photok.model.database.entity.Photo
import dev.leonlatsch.photok.model.database.entity.TagTable
import dev.leonlatsch.photok.model.database.ref.PhotoTagCrossRefTable
import dev.leonlatsch.photok.model.database.ref.TagWithCount
import kotlinx.coroutines.flow.Flow

@Dao
abstract class TagDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insert(tag: TagTable): Long

    @Query("SELECT * FROM tag WHERE name = :name COLLATE NOCASE LIMIT 1")
    abstract suspend fun getByName(name: String): TagTable?

    @Query("SELECT * FROM tag WHERE tag_uuid = :uuid")
    abstract suspend fun getTag(uuid: String): TagTable?

    @Query("SELECT * FROM tag WHERE tag_uuid = :uuid")
    abstract fun observeTag(uuid: String): Flow<TagTable?>

    @Query(
        """
        SELECT t.*, COUNT(ref.photo_uuid) AS photo_count
        FROM tag t
        LEFT JOIN photo_tags_cross_ref ref ON t.tag_uuid = ref.tag_uuid
        GROUP BY t.tag_uuid
        ORDER BY photo_count DESC, t.name COLLATE NOCASE ASC
        """
    )
    abstract fun observeAllTagsWithCount(): Flow<List<TagWithCount>>

    @Query(
        """
        SELECT t.*
        FROM tag t
        INNER JOIN photo_tags_cross_ref ref ON t.tag_uuid = ref.tag_uuid
        WHERE ref.photo_uuid = :photoUUID
        ORDER BY t.name COLLATE NOCASE ASC
        """
    )
    abstract fun observeTagsForPhoto(photoUUID: String): Flow<List<TagTable>>

    @Query(
        """
        SELECT DISTINCT t.*
        FROM tag t
        INNER JOIN photo_tags_cross_ref ref ON t.tag_uuid = ref.tag_uuid
        WHERE ref.photo_uuid IN (:photoUUIDs)
        ORDER BY t.name COLLATE NOCASE ASC
        """
    )
    abstract fun observeTagsForPhotos(photoUUIDs: List<String>): Flow<List<TagTable>>

    @Query(
        """
        SELECT p.*
        FROM photo p
        INNER JOIN photo_tags_cross_ref ref ON p.photo_uuid = ref.photo_uuid
        WHERE ref.tag_uuid = :tagUUID
        ORDER BY p.importedAt DESC
        """
    )
    abstract fun observePhotosForTag(tagUUID: String): Flow<List<Photo>>

    @Query(
        """
        SELECT DISTINCT ref.photo_uuid
        FROM photo_tags_cross_ref ref
        INNER JOIN tag t ON t.tag_uuid = ref.tag_uuid
        WHERE t.name LIKE '%' || :query || '%' COLLATE NOCASE
        """
    )
    abstract fun observePhotoUuidsByTagNameQuery(query: String): Flow<List<String>>

    @Query(
        """
        SELECT photo_uuid
        FROM photo_tags_cross_ref
        WHERE tag_uuid IN (:tagUUIDs)
        GROUP BY photo_uuid
        HAVING COUNT(DISTINCT tag_uuid) = :tagCount
        """
    )
    abstract fun observePhotoUuidsHavingAllTags(
        tagUUIDs: List<String>,
        tagCount: Int,
    ): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertRef(ref: PhotoTagCrossRefTable)

    @Transaction
    open suspend fun link(photoUUIDs: List<String>, tagUUID: String) {
        val now = System.currentTimeMillis()
        photoUUIDs.forEach { photoUUID ->
            insertRef(
                PhotoTagCrossRefTable(
                    tagUUID = tagUUID,
                    photoUUID = photoUUID,
                    linkedAt = now,
                )
            )
        }
    }

    @Query("DELETE FROM photo_tags_cross_ref WHERE tag_uuid = :tagUUID AND photo_uuid IN (:photoUUIDs)")
    abstract suspend fun unlink(photoUUIDs: List<String>, tagUUID: String)

    @Query("DELETE FROM photo_tags_cross_ref WHERE photo_uuid = :photoUUID")
    abstract suspend fun unlinkPhoto(photoUUID: String)

    @Query("DELETE FROM photo_tags_cross_ref WHERE tag_uuid = :tagUUID")
    abstract suspend fun removeAllPhotosFromTag(tagUUID: String)

    @Query("UPDATE tag SET name = :newName WHERE tag_uuid = :tagUUID")
    abstract suspend fun renameTag(tagUUID: String, newName: String)

    @Query("DELETE FROM tag WHERE tag_uuid = :tagUUID")
    abstract suspend fun deleteTag(tagUUID: String)

    @Transaction
    open suspend fun unlinkAndDeleteTag(tagUUID: String) {
        removeAllPhotosFromTag(tagUUID)
        deleteTag(tagUUID)
    }

    @Query("DELETE FROM tag")
    abstract suspend fun deleteAll()

    @Query("DELETE FROM photo_tags_cross_ref")
    abstract suspend fun unlinkAll()
}
