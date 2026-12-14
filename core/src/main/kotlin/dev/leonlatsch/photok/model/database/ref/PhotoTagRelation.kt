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

package dev.leonlatsch.photok.model.database.ref

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import dev.leonlatsch.photok.model.database.entity.TagTable

private const val TAG_UUID = "tag_uuid"
private const val PHOTO_UUID = "photo_uuid"

@Entity(
    primaryKeys = [TAG_UUID, PHOTO_UUID],
    tableName = PhotoTagCrossRefTable.TABLE_NAME,
)
data class PhotoTagCrossRefTable(
    @ColumnInfo(name = TAG_UUID) val tagUUID: String,
    @ColumnInfo(name = PHOTO_UUID, index = true) val photoUUID: String,
    @ColumnInfo(name = COL_LINKED_AT) val linkedAt: Long,
) {
    companion object {
        const val TABLE_NAME = "photo_tags_cross_ref"
        const val COL_LINKED_AT = "linked_at"
    }
}

data class TagWithCount(
    @Embedded val tag: TagTable,
    @ColumnInfo(name = "photo_count") val photoCount: Int,
)
