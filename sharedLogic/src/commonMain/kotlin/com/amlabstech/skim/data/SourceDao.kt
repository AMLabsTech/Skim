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
    suspend fun insert(source: SourceEntity)

    @Query("UPDATE sources SET name = :name, url = :url, xml = :xml WHERE id = :id")
    suspend fun update(id: Long, name: String, url: String, xml: String)

    @Query("UPDATE sources SET xml = :xml WHERE id = :id")
    suspend fun updateXml(id: Long, xml: String)

    @Query("DELETE FROM sources WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}
