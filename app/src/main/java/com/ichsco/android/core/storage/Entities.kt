package org.ichoose.app.core.storage

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "feed_posts")
data class FeedPostEntity(
    @PrimaryKey val id: Long,
    val uuid: String,
    val isPinned: Boolean,
    val authorName: String,
    val body: String,
    val createdAt: String,
    val updatedAt: String,
    val likesCount: Int,
    val commentsCount: Int,
    val likedByMe: Boolean,
    val canEdit: Boolean,
    val canDelete: Boolean,
    val attachmentsJson: String,
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val createdAt: String,
    val deepLink: String,
    val isRead: Boolean,
)

@Entity(tableName = "users")
data class UserSummaryEntity(
    @PrimaryKey val id: String,
    val displayName: String,
)
