package org.ichoose.app.core.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MobileUserDto(
    val id: Long,
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null,
    val email: String? = null,
    @Json(name = "family_id") val familyId: Long? = null,
    val roles: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class AuthLoginResponse(
    val token: String,
    @Json(name = "token_type") val tokenType: String,
    val abilities: List<String> = emptyList(),
    val user: MobileUserDto,
)

@JsonClass(generateAdapter = true)
data class NotificationPreferencesDto(
    val preferences: Map<String, Boolean> = emptyMap(),
    @Json(name = "quiet_hours_start") val quietHoursStart: String? = null,
    @Json(name = "quiet_hours_end") val quietHoursEnd: String? = null,
    @Json(name = "quiet_hours_timezone") val quietHoursTimezone: String? = null,
)

@JsonClass(generateAdapter = true)
data class NotificationPreferencesResponseDto(
    @Json(name = "notification_preferences") val notificationPreferences: NotificationPreferencesDto,
)

@JsonClass(generateAdapter = true)
data class NotificationPreferencesUpdateRequestDto(
    val preferences: Map<String, Boolean>,
    @Json(name = "quiet_hours_start") val quietHoursStart: String,
    @Json(name = "quiet_hours_end") val quietHoursEnd: String,
    @Json(name = "quiet_hours_timezone") val quietHoursTimezone: String,
)

@JsonClass(generateAdapter = true)
data class BootstrapResponseDto(
    val user: MobileUserDto,
    @Json(name = "notification_preferences") val notificationPreferences: NotificationPreferencesDto,
    val features: Map<String, Boolean> = emptyMap(),
)

@JsonClass(generateAdapter = true)
data class FeedPostAuthorDto(
    val id: Long? = null,
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null,
)

@JsonClass(generateAdapter = true)
data class FeedAttachmentDto(
    val id: Long,
    val position: Int,
    @Json(name = "mime_type") val mimeType: String,
    @Json(name = "size_bytes") val sizeBytes: Long,
    val width: Int? = null,
    val height: Int? = null,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
    @Json(name = "medium_url") val mediumUrl: String? = null,
    @Json(name = "original_url") val originalUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class FeedPostDto(
    val id: Long,
    val uuid: String,
    val content: String,
    @Json(name = "audience_type") val audienceType: String? = null,
    @Json(name = "audience_roles") val audienceRoles: List<String>? = null,
    @Json(name = "audience_users") val audienceUsers: List<Long>? = null,
    @Json(name = "is_pinned") val isPinned: Boolean,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "updated_at") val updatedAt: String,
    val author: FeedPostAuthorDto,
    @Json(name = "likes_count") val likesCount: Int,
    @Json(name = "comments_count") val commentsCount: Int,
    @Json(name = "liked_by_me") val likedByMe: Boolean,
    @Json(name = "can_edit") val canEdit: Boolean,
    @Json(name = "can_delete") val canDelete: Boolean,
    val attachments: List<FeedAttachmentDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class FeedMentionUserDto(
    val id: Long,
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null,
    @Json(name = "full_name") val fullName: String? = null,
)

@JsonClass(generateAdapter = true)
data class FeedMentionRoleDto(
    val name: String,
    val display: String? = null,
)

@JsonClass(generateAdapter = true)
data class FeedMentionSearchDto(
    val users: List<FeedMentionUserDto> = emptyList(),
    val roles: List<FeedMentionRoleDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class FeedCommentDto(
    val id: Long,
    @Json(name = "post_id") val postId: Long,
    @Json(name = "reply_to_id") val replyToId: Long? = null,
    val content: String,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "updated_at") val updatedAt: String,
    val author: FeedPostAuthorDto,
    @Json(name = "likes_count") val likesCount: Int,
    @Json(name = "liked_by_me") val likedByMe: Boolean,
    @Json(name = "can_edit") val canEdit: Boolean,
    @Json(name = "can_delete") val canDelete: Boolean,
    val attachments: List<FeedAttachmentDto> = emptyList(),
    val replies: List<FeedCommentDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class PaginationMetaDto(
    val cursor: Long? = null,
    @Json(name = "has_more") val hasMore: Boolean = false,
    @Json(name = "updated_after") val updatedAfter: String? = null,
)

@JsonClass(generateAdapter = true)
data class MobileNotificationDto(
    val id: Long,
    val type: String,
    val title: String,
    val body: String,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "is_read") val isRead: Boolean,
    @Json(name = "deep_link") val deepLink: String? = null,
    val meta: Map<String, Any> = emptyMap(),
)

@JsonClass(generateAdapter = true)
data class UnreadSummaryDto(
    @Json(name = "total_unread") val totalUnread: Int,
    val conversations: Int,
)

@JsonClass(generateAdapter = true)
data class InvoiceDto(
    val id: Long,
    @Json(name = "family_id") val familyId: Long,
    val description: String? = null,
    @Json(name = "invoice_date") val invoiceDate: String? = null,
    @Json(name = "due_date") val dueDate: String? = null,
    val status: String,
    val total: Double,
    @Json(name = "amount_paid") val amountPaid: Double,
    @Json(name = "balance_due") val balanceDue: Double,
    @Json(name = "pay_url") val payUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class InvoicePayLinkDto(
    @Json(name = "invoice_id") val invoiceId: Long,
    @Json(name = "pay_url") val payUrl: String,
    @Json(name = "expires_at") val expiresAt: String,
)

@JsonClass(generateAdapter = true)
data class InvoiceVenmoLinkDto(
    @Json(name = "invoice_id") val invoiceId: Long,
    @Json(name = "venmo_url") val venmoUrl: String,
    @Json(name = "fallback_pay_url") val fallbackPayUrl: String? = null,
    @Json(name = "expires_at") val expiresAt: String,
)

@JsonClass(generateAdapter = true)
data class InvoicePaymentStatusDto(
    @Json(name = "invoice_id") val invoiceId: Long,
    val status: String,
    @Json(name = "amount_paid") val amountPaid: Double,
    @Json(name = "balance_due") val balanceDue: Double,
)

@JsonClass(generateAdapter = true)
data class DeviceRegistrationDto(
    val id: Long,
    @Json(name = "is_active") val isActive: Boolean,
)

@JsonClass(generateAdapter = true)
data class DeviceHeartbeatDto(
    val id: Long,
    @Json(name = "last_seen_at") val lastSeenAt: String,
)

@JsonClass(generateAdapter = true)
data class MobileMessageDto(
    val id: Long,
    @Json(name = "conversation_id") val conversationId: Long,
    val content: String,
    val type: String? = null,
    val metadata: Any? = null,
    @Json(name = "sent_at") val sentAt: String,
    @Json(name = "edited_at") val editedAt: String? = null,
    @Json(name = "is_deleted") val isDeleted: Boolean = false,
    @Json(name = "deleted_at") val deletedAt: String? = null,
    @Json(name = "read_count") val readCount: Int = 0,
    @Json(name = "is_read_by_me") val isReadByMe: Boolean = false,
    val sender: MobileMessageSenderDto? = null,
)

@JsonClass(generateAdapter = true)
data class MobileConversationDto(
    val id: Long,
    val name: String? = null,
    val type: String,
    @Json(name = "is_active") val isActive: Boolean,
    @Json(name = "last_message_at") val lastMessageAt: String? = null,
    @Json(name = "unread_count") val unreadCount: Int,
    @Json(name = "participants_count") val participantsCount: Int,
    @Json(name = "latest_message") val latestMessage: MobileLatestMessageDto? = null,
    val participants: List<MobileConversationParticipantDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class MobileMessageSenderDto(
    val id: Long? = null,
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null,
)

@JsonClass(generateAdapter = true)
data class MobileLatestMessageDto(
    val id: Long? = null,
    val content: String? = null,
    val sender: MobileMessageSenderDto? = null,
    @Json(name = "sent_at") val sentAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class MobileConversationParticipantDto(
    val id: Long,
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null,
)
