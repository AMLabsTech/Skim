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
               s.name AS sourceName, fi.link AS link, fi.pubDate AS pubDate,
               fi.isRead AS isRead, fi.isSaved AS isSaved
        FROM feed_items fi
        JOIN sources s ON s.id = fi.sourceId
        ORDER BY fi.pubDate DESC, fi.id DESC
        """,
    )
    fun observeAll(): Flow<List<FeedItem>>

    /** Inserts items ignoring duplicates (by sourceId + guid). Returns row IDs, or -1L for ignored rows. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<FeedItemEntity>): List<Long>

    @Query("UPDATE feed_items SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("UPDATE feed_items SET isRead = :read WHERE id IN (:ids)")
    suspend fun setReadByIds(ids: List<Long>, read: Boolean)

    @Query("UPDATE feed_items SET isSaved = :saved WHERE id = :id")
    suspend fun setSaved(id: Long, saved: Boolean)

    @Query("DELETE FROM feed_items WHERE sourceId = :sourceId")
    suspend fun deleteBySource(sourceId: Long)
}