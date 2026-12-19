package com.amlabstech.skim.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY id DESC")
    fun observeAll(): Flow<List<SourceEntity>>

    @Query("SELECT * FROM sources ORDER BY id DESC")
    suspend fun getAll(): List<SourceEntity>

    @Insert
    suspend fun insert(source: SourceEntity): Long

    @Query("UPDATE sources SET name = :name, url = :url, refreshIntervalMinutes = :refreshIntervalMinutes WHERE id = :id")
    suspend fun update(id: Long, name: String, url: String, refreshIntervalMinutes: Int)

    @Query("UPDATE sources SET iconUrl = :iconUrl WHERE id = :id")
    suspend fun updateIcon(id: Long, iconUrl: String?)

    @Query("UPDATE sources SET lastRefreshedAt = :timestamp WHERE id = :id")
    suspend fun updateLastRefreshedAt(id: Long, timestamp: Long)

    @Query("DELETE FROM sources WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}