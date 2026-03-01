package org.ichoose.app.core.storage

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface FeedDao {
    @Query("SELECT * FROM feed_posts ORDER BY isPinned DESC, createdAt DESC")
    suspend fun all(): List<FeedPostEntity>

    @Query("DELETE FROM feed_posts")
    suspend fun clear()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FeedPostEntity>)

    @Transaction
    suspend fun replaceAll(items: List<FeedPostEntity>) {
        clear()
        insertAll(items)
    }
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    suspend fun all(): List<NotificationEntity>

    @Query("DELETE FROM notifications")
    suspend fun clear()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :notificationId")
    suspend fun markRead(notificationId: String)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllRead()

    @Transaction
    suspend fun replaceAll(items: List<NotificationEntity>) {
        clear()
        insertAll(items)
    }
}
