package org.ichoose.app.core.network

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface AuthApi {
    @POST("api/mobile/auth/login")
    suspend fun login(@Body body: Map<String, @JvmSuppressWildcards String>): MobileEnvelope<AuthLoginResponse>

    @POST("api/mobile/auth/logout")
    suspend fun logout(): MobileEnvelope<Map<String, String>>

    @POST("api/mobile/auth/logout-all")
    suspend fun logoutAll(): MobileEnvelope<Map<String, String>>

    @GET("api/mobile/me")
    suspend fun me(): MobileEnvelope<BootstrapResponseDto>

    @GET("api/mobile/bootstrap")
    suspend fun bootstrap(): MobileEnvelope<BootstrapResponseDto>

    @GET("api/mobile/auth/notification-preferences")
    suspend fun notificationPreferences(): MobileEnvelope<NotificationPreferencesResponseDto>

    @PUT("api/mobile/auth/notification-preferences")
    suspend fun updateNotificationPreferences(@Body body: NotificationPreferencesUpdateRequestDto): MobileEnvelope<NotificationPreferencesResponseDto>
}

interface FeedApi {
    @GET("api/mobile/feed/posts")
    suspend fun posts(
        @Query("limit") limit: Int,
        @Query("cursor") cursor: Long?,
        @Query("updated_after") updatedAfter: String? = null,
    ): MobileEnvelope<List<FeedPostDto>>

    @Multipart
    @POST("api/mobile/feed/posts")
    suspend fun createPost(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Part("content") content: RequestBody,
        @Part("mention_user_ids[]") mentionUserIds: List<@JvmSuppressWildcards RequestBody> = emptyList(),
        @Part("mention_roles[]") mentionRoles: List<@JvmSuppressWildcards RequestBody> = emptyList(),
        @Part attachments: List<MultipartBody.Part> = emptyList(),
    ): MobileEnvelope<FeedPostDto>

    @GET("api/mobile/feed/mentions/search")
    suspend fun searchMentions(
        @Query("query") query: String,
        @Query("limit") limit: Int = 10,
    ): MobileEnvelope<FeedMentionSearchDto>

    @PATCH("api/mobile/feed/posts/{post}")
    suspend fun updatePost(@Path("post") postId: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): MobileEnvelope<FeedPostDto>

    @DELETE("api/mobile/feed/posts/{post}")
    suspend fun deletePost(@Path("post") postId: Long): MobileEnvelope<Map<String, Boolean>>

    @POST("api/mobile/feed/posts/{post}/like")
    suspend fun likePost(@Path("post") postId: Long): MobileEnvelope<Map<String, Any>>

    @DELETE("api/mobile/feed/posts/{post}/like")
    suspend fun unlikePost(@Path("post") postId: Long): MobileEnvelope<Map<String, Any>>

    @GET("api/mobile/feed/posts/{post}/comments")
    suspend fun comments(
        @Path("post") postId: Long,
        @Query("limit") limit: Int,
        @Query("cursor") cursor: Long?,
        @Query("updated_after") updatedAfter: String? = null,
    ): MobileEnvelope<List<FeedCommentDto>>

    @Multipart
    @POST("api/mobile/feed/posts/{post}/comments")
    suspend fun createComment(
        @Path("post") postId: Long,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Part("content") content: RequestBody,
        @Part("reply_to_id") replyToId: RequestBody? = null,
        @Part attachments: List<MultipartBody.Part> = emptyList(),
    ): MobileEnvelope<FeedCommentDto>

    @PATCH("api/mobile/feed/comments/{comment}")
    suspend fun updateComment(@Path("comment") commentId: Long, @Body body: Map<String, @JvmSuppressWildcards String>): MobileEnvelope<FeedCommentDto>

    @DELETE("api/mobile/feed/comments/{comment}")
    suspend fun deleteComment(@Path("comment") commentId: Long): MobileEnvelope<Map<String, Boolean>>

    @POST("api/mobile/feed/comments/{comment}/like")
    suspend fun likeComment(@Path("comment") commentId: Long): MobileEnvelope<Map<String, Any>>

    @DELETE("api/mobile/feed/comments/{comment}/like")
    suspend fun unlikeComment(@Path("comment") commentId: Long): MobileEnvelope<Map<String, Any>>
}

interface MessageApi {
    @GET("api/mobile/messaging/conversations")
    suspend fun conversations(
        @Query("limit") limit: Int,
        @Query("cursor") cursor: Long?,
        @Query("updated_after") updatedAfter: String? = null,
    ): MobileEnvelope<List<MobileConversationDto>>

    @DELETE("api/mobile/messaging/conversations/{conversation}")
    suspend fun deleteConversation(@Path("conversation") conversationId: Long): MobileEnvelope<Map<String, Any>>

    @GET("api/mobile/messaging/conversations/{conversation}/messages")
    suspend fun messages(
        @Path("conversation") conversationId: Long,
        @Query("limit") limit: Int = 50,
        @Query("before") before: Long? = null,
    ): MobileEnvelope<Any>

    @POST("api/mobile/messaging/conversations/{conversation}/messages")
    suspend fun sendMessage(
        @Path("conversation") conversationId: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any>,
    ): MobileEnvelope<Map<String, Any>>

    @PATCH("api/mobile/messaging/conversations/{conversation}/messages/{message}")
    suspend fun updateMessage(
        @Path("conversation") conversationId: Long,
        @Path("message") messageId: Long,
        @Body body: Map<String, @JvmSuppressWildcards Any>,
    ): MobileEnvelope<Map<String, Any>>

    @DELETE("api/mobile/messaging/conversations/{conversation}/messages/{message}")
    suspend fun deleteMessage(
        @Path("conversation") conversationId: Long,
        @Path("message") messageId: Long,
    ): MobileEnvelope<Map<String, Any>>

    @POST("api/mobile/messaging/conversations/{conversation}/messages/{message}/restore")
    suspend fun restoreMessage(
        @Path("conversation") conversationId: Long,
        @Path("message") messageId: Long,
    ): MobileEnvelope<Map<String, Any>>

    @POST("api/mobile/messaging/conversations/{conversation}/read")
    suspend fun markRead(@Path("conversation") conversationId: Long): MobileEnvelope<Map<String, Any>>

    @POST("api/mobile/messaging/conversations/direct")
    suspend fun startDirectConversation(@Body body: Map<String, @JvmSuppressWildcards Long>): MobileEnvelope<Map<String, Any>>

    @GET("api/mobile/messaging/search")
    suspend fun search(
        @Query("query") query: String,
        @Query("limit") limit: Int? = null,
        @Query("scope") scope: String? = null,
    ): MobileEnvelope<Map<String, Any>>

    @GET("api/mobile/messaging/unread-summary")
    suspend fun unreadSummary(): MobileEnvelope<UnreadSummaryDto>
}

interface BillingApi {
    @GET("api/mobile/invoices")
    suspend fun invoices(): MobileEnvelope<List<InvoiceDto>>

    @GET("api/mobile/invoices/{invoice}")
    suspend fun invoice(@Path("invoice") invoiceId: Long): MobileEnvelope<InvoiceDto>

    @POST("api/mobile/invoices/{invoice}/pay-link")
    suspend fun payLink(@Path("invoice") invoiceId: Long): MobileEnvelope<InvoicePayLinkDto>

    @POST("api/mobile/invoices/{invoice}/venmo-link")
    suspend fun venmoLink(@Path("invoice") invoiceId: Long): MobileEnvelope<InvoiceVenmoLinkDto>

    @GET("api/mobile/invoices/{invoice}/payment-status")
    suspend fun paymentStatus(@Path("invoice") invoiceId: Long): MobileEnvelope<InvoicePaymentStatusDto>
}

interface NotificationApi {
    @GET("api/mobile/notifications")
    suspend fun notifications(
        @Query("cursor") cursor: Long?,
        @Query("limit") limit: Int,
    ): MobileEnvelope<List<MobileNotificationDto>>

    @POST("api/mobile/notifications/{notification}/read")
    suspend fun read(@Path("notification") notificationId: Long): MobileEnvelope<Map<String, Any>>

    @POST("api/mobile/notifications/read-all")
    suspend fun readAll(): MobileEnvelope<Map<String, String>>

    @POST("api/mobile/devices/register")
    suspend fun registerDevice(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: Map<String, @JvmSuppressWildcards String>,
    ): MobileEnvelope<DeviceRegistrationDto>

    @POST("api/mobile/devices/unregister")
    suspend fun unregisterDevice(@Body body: Map<String, @JvmSuppressWildcards String>): MobileEnvelope<Map<String, String>>

    @POST("api/mobile/devices/heartbeat")
    suspend fun heartbeat(@Body body: Map<String, @JvmSuppressWildcards String>): MobileEnvelope<DeviceHeartbeatDto>
}

interface DataApi {
    @GET("api/mobile/announcements")
    suspend fun announcements(): MobileEnvelope<List<Map<String, Any>>>

    @GET("api/mobile/events")
    suspend fun events(
        @Query("from") from: String?,
        @Query("to") to: String?,
    ): MobileEnvelope<List<Map<String, Any>>>
}
