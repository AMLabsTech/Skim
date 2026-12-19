package com.amlabstech.skim.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sources")
data class SourceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val url: String,
    val iconUrl: String? = null,
    @ColumnInfo(defaultValue = "30")
    val refreshIntervalMinutes: Int = 30,
    val lastRefreshedAt: Long? = null,
)