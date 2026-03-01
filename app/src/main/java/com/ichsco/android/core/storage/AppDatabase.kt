package org.ichoose.app.core.storage

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [FeedPostEntity::class, NotificationEntity::class, UserSummaryEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun feedDao(): FeedDao
    abstract fun notificationDao(): NotificationDao
}
