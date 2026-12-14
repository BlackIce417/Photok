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

package dev.leonlatsch.photok.model.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = TagTable.TABLE_NAME,
    indices = [Index(value = [TagTable.COL_NAME], unique = true)],
)
data class TagTable(
    @ColumnInfo(name = COL_NAME)
    val name: String,
    @PrimaryKey
    @ColumnInfo(name = TAG_UUID)
    val uuid: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = COL_CREATED_AT, defaultValue = "0")
    val createdAt: Long = System.currentTimeMillis(),
) {
    companion object {
        const val TABLE_NAME = "tag"
        const val TAG_UUID = "tag_uuid"
        const val COL_NAME = "name"
        const val COL_CREATED_AT = "created_at"
    }
}
