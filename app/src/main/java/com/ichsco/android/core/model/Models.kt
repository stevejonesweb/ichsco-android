package org.ichoose.app.core.model

data class FeedPost(
    val id: Long,
    val uuid: String,
    val authorName: String,
    val body: String,
    val createdAt: String,
    val updatedAt: String,
    val isPinned: Boolean,
    val likesCount: Int,
    val commentsCount: Int,
    val likedByMe: Boolean,
    val canEdit: Boolean,
    val canDelete: Boolean,
    val audienceType: String = "all",
    val audienceRoles: List<String> = emptyList(),
    val audienceUsers: List<Long> = emptyList(),
    val attachments: List<FeedAttachment> = emptyList(),
)

data class FeedMentionOption(
    val token: String,
    val display: String,
    val userId: Long? = null,
    val role: String? = null,
)

data class FeedAttachment(
    val id: Long,
    val position: Int,
    val mimeType: String,
    val sizeBytes: Long,
    val thumbnailUrl: String?,
    val mediumUrl: String?,
    val originalUrl: String?,
)

data class FeedComment(
    val id: Long,
    val postId: Long,
    val replyToId: Long?,
    val content: String,
    val authorName: String,
    val createdAt: String,
    val likesCount: Int,
    val likedByMe: Boolean,
    val canEdit: Boolean,
    val canDelete: Boolean,
    val attachments: List<FeedAttachment> = emptyList(),
    val replies: List<FeedComment> = emptyList(),
)

data class MobileNotification(
    val id: String,
    val title: String,
    val body: String,
    val createdAt: String,
    val deepLink: String,
    val isRead: Boolean,
)

data class UnreadSummary(
    val totalUnread: Int,
    val conversationsWithUnread: Int,
)

data class MessagingParticipant(
    val id: Long,
    val fullName: String,
)

data class MessagingMessage(
    val id: Long,
    val conversationId: Long,
    val content: String,
    val sentAt: String,
    val senderId: Long?,
    val senderName: String,
    val isReadByMe: Boolean,
    val isDeleted: Boolean = false,
    val deletedAt: String? = null,
)

data class MessagingConversation(
    val id: Long,
    val name: String,
    val type: String,
    val isActive: Boolean,
    val lastMessageAt: String?,
    val unreadCount: Int,
    val participantsCount: Int,
    val latestMessagePreview: String?,
    val latestSenderName: String?,
    val latestSentAt: String?,
    val participants: List<MessagingParticipant> = emptyList(),
)

data class MessagingUserOption(
    val id: Long,
    val fullName: String,
    val roles: List<String> = emptyList(),
)

data class ProfileIdentity(
    val id: Long,
    val fullName: String,
    val email: String,
    val familyId: Long?,
    val roles: List<String>,
)

data class ProfileNotificationSettings(
    val preferences: Map<String, Boolean>,
    val quietHoursStart: String,
    val quietHoursEnd: String,
    val quietHoursTimezone: String,
)

data class ProfileData(
    val identity: ProfileIdentity,
    val notifications: ProfileNotificationSettings,
)
