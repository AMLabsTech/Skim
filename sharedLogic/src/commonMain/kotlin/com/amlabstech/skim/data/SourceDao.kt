package com.amlabstech.skim.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY id DESC")
    fun observeAll(): Flow<List<SourceEntity>>

    @Insert
    suspend fun insert(source: SourceEntity)
}
