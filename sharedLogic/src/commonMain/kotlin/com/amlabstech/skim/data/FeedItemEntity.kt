package com.amlabstech.skim.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "feed_items",
    foreignKeys = [
        ForeignKey(
            entity = SourceEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sourceId", "guid"], unique = true)],
)
data class FeedItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sourceId: Long,
    val guid: String,
    val title: String,
    val imageUrl: String?,
    val pubDate: Long?,
    val link: String?,
    @ColumnInfo(defaultValue = "0")
    val isRead: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val isSaved: Boolean = false,
)