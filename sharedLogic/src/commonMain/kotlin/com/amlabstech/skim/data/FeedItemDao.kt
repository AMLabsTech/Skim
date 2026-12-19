package com.amlabstech.skim.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FeedItemDao {
    @Query(
        """
        SELECT fi.id AS id, fi.title AS title, fi.imageUrl AS imageUrl, fi.sourceId AS sourceId,
               s.name AS sourceName, fi.link AS link, fi.pubDate AS pubDate
        FROM feed_items fi
        JOIN sources s ON s.id = fi.sourceId
        ORDER BY fi.pubDate DESC, fi.id DESC
        """,
    )
    fun observeAll(): Flow<List<FeedItem>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<FeedItemEntity>)

    @Query("DELETE FROM feed_items WHERE sourceId = :sourceId")
    suspend fun deleteBySource(sourceId: Long)
}