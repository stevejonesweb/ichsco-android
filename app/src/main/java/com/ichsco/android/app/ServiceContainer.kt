package org.ichoose.app.app

import android.content.Context
import android.net.Uri
import androidx.room.Room
import org.ichoose.app.BuildConfig
import org.ichoose.app.core.auth.SessionStore
import org.ichoose.app.core.media.AttachmentContext
import org.ichoose.app.core.media.AttachmentPartFactory
import org.ichoose.app.core.media.AttachmentValidationResult
import org.ichoose.app.core.media.AttachmentValidator
import org.ichoose.app.core.media.UploadAttachment
import org.ichoose.app.core.model.FeedPost
import org.ichoose.app.core.model.FeedMentionOption
import org.ichoose.app.core.model.FeedComment
import org.ichoose.app.core.model.MessagingConversation
import org.ichoose.app.core.model.MessagingMessage
import org.ichoose.app.core.model.MessagingParticipant
import org.ichoose.app.core.model.MessagingUserOption
import org.ichoose.app.core.model.MobileNotification
import org.ichoose.app.core.model.ProfileData
import org.ichoose.app.core.model.ProfileIdentity
import org.ichoose.app.core.model.ProfileNotificationSettings
import org.ichoose.app.core.model.UnreadSummary
import org.ichoose.app.core.network.AuthApi
import org.ichoose.app.core.network.AuthLoginResponse
import org.ichoose.app.core.network.BillingApi
import org.ichoose.app.core.network.DataApi
import org.ichoose.app.core.network.FeedApi
import org.ichoose.app.core.network.FeedAttachmentDto
import org.ichoose.app.core.network.FeedCommentDto
import org.ichoose.app.core.network.FeedPostDto
import org.ichoose.app.core.network.InvoiceDto
import org.ichoose.app.core.network.InvoicePayLinkDto
import org.ichoose.app.core.network.InvoicePaymentStatusDto
import org.ichoose.app.core.network.InvoiceVenmoLinkDto
import org.ichoose.app.core.network.MessageApi
import org.ichoose.app.core.network.MobileConversationDto
import org.ichoose.app.core.network.MobileEnvelope
import org.ichoose.app.core.network.MobileMessageSenderDto
import org.ichoose.app.core.network.MobileNotificationDto
import org.ichoose.app.core.network.NotificationApi
import org.ichoose.app.core.network.NotificationPreferencesUpdateRequestDto
import org.ichoose.app.core.network.NotificationPreferencesResponseDto
import org.ichoose.app.core.network.UnauthorizedInterceptor
import org.ichoose.app.core.network.UnreadSummaryDto
import org.ichoose.app.core.network.VersionInterceptor
import org.ichoose.app.core.storage.AppDatabase
import org.ichoose.app.core.storage.FeedPostEntity
import org.ichoose.app.core.storage.NotificationEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.google.android.gms.tasks.Task
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.HttpException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID
import kotlin.coroutines.resume

class ServiceContainer(context: Context) {
    private val sessionStore = SessionStore(context)
    private val appDatabase = Room.databaseBuilder(context, AppDatabase::class.java, "ichsco.db")
        .fallbackToDestructiveMigration()
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(VersionInterceptor(BuildConfig.API_VERSION))
        .addInterceptor(AuthHeaderInterceptor(sessionStore))
        .addInterceptor(UnauthorizedInterceptor(sessionStore))
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .addConverterFactory(
            MoshiConverterFactory.create(
                Moshi.Builder()
                    .addLast(KotlinJsonAdapterFactory())
                    .build(),
            ),
        )
        .client(okHttpClient)
        .build()

    private val authApi = retrofit.create(AuthApi::class.java)
    private val feedApi = retrofit.create(FeedApi::class.java)
    private val messageApi = retrofit.create(MessageApi::class.java)
    private val billingApi = retrofit.create(BillingApi::class.java)
    private val notificationApi = retrofit.create(NotificationApi::class.java)
    private val dataApi = retrofit.create(DataApi::class.java)

    val mobileRepository = MobileRepository(
        authApi = authApi,
        feedApi = feedApi,
        messageApi = messageApi,
        billingApi = billingApi,
        notificationApi = notificationApi,
        dataApi = dataApi,
        sessionStore = sessionStore,
        db = appDatabase,
        attachmentPartFactory = AttachmentPartFactory(context.contentResolver),
    )
}

class MobileRepository(
    private val authApi: AuthApi,
    private val feedApi: FeedApi,
    private val messageApi: MessageApi,
    private val billingApi: BillingApi,
    private val notificationApi: NotificationApi,
    private val dataApi: DataApi,
    private val sessionStore: SessionStore,
    private val db: AppDatabase,
    private val attachmentPartFactory: AttachmentPartFactory,
) {
    private val featureFlagsState = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    suspend fun login(email: String, password: String, deviceName: String): LoginResult = withContext(Dispatchers.IO) {
        try {
            val envelope = authApi.login(
                mapOf(
                    "email" to email,
                    "password" to password,
                    "device_name" to deviceName,
                    "platform" to "android",
                    "app_version" to "1.0.0",
                ),
            )

            if (!envelope.success) {
                return@withContext LoginResult(
                    success = false,
                    errorMessage = envelope.message ?: "Login failed.",
                )
            }

            val data = envelope.data
            if (data == null || data.token.isBlank()) {
                return@withContext LoginResult(
                    success = false,
                    errorMessage = "Login response was missing a token.",
                )
            }

            persistSession(data)
            LoginResult(success = true)
        } catch (t: Throwable) {
            LoginResult(
                success = false,
                errorMessage = t.toLoginErrorMessage(),
            )
        }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        readStoredFcmToken()?.let { token ->
            runCatching { notificationApi.unregisterDevice(mapOf("fcm_token" to token)).requireSuccess("devices/unregister") }
        }
        runCatching { authApi.logout().requireSuccess("auth/logout") }
        sessionStore.clear()
    }

    suspend fun logoutAll() = withContext(Dispatchers.IO) {
        readStoredFcmToken()?.let { token ->
            runCatching { notificationApi.unregisterDevice(mapOf("fcm_token" to token)).requireSuccess("devices/unregister") }
        }
        runCatching { authApi.logoutAll().requireSuccess("auth/logout-all") }
        sessionStore.clear()
    }

    suspend fun bootstrap(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val data = authApi.bootstrap().requireData("auth/bootstrap")
            featureFlagsState.value = data.features
            data
        }.isSuccess
    }

    suspend fun refreshBootstrapFeatures(): Result<Map<String, Boolean>> = withContext(Dispatchers.IO) {
        runCatching {
            val features = authApi.bootstrap().requireData("auth/bootstrap").features
            featureFlagsState.value = features
            features
        }
    }

    fun observeFeatureFlags(): StateFlow<Map<String, Boolean>> = featureFlagsState.asStateFlow()

    fun isFeatureEnabled(flag: String): Boolean = featureFlagsState.value[flag] == true

    fun toUploadAttachments(uris: List<Uri>): List<UploadAttachment> = attachmentPartFactory.fromUris(uris)

    suspend fun profileData(): Result<ProfileData> = withContext(Dispatchers.IO) {
        runCatching {
            val me = authApi.me().requireData("auth/me")
            val preferences = authApi.notificationPreferences().requireData("auth/notification-preferences")
            ProfileData(
                identity = me.user.toDomainIdentity(),
                notifications = preferences.toDomainSettings(),
            )
        }
    }

    suspend fun updateProfileNotificationSettings(
        preferences: Map<String, Boolean>,
        quietHoursStart: String,
        quietHoursEnd: String,
        quietHoursTimezone: String,
    ): Result<ProfileNotificationSettings> = withContext(Dispatchers.IO) {
        runCatching {
            authApi.updateNotificationPreferences(
                NotificationPreferencesUpdateRequestDto(
                    preferences = preferences,
                    quietHoursStart = quietHoursStart,
                    quietHoursEnd = quietHoursEnd,
                    quietHoursTimezone = quietHoursTimezone,
                ),
            ).requireData("auth/notification-preferences").toDomainSettings()
        }
    }

    suspend fun unreadSummary(): UnreadSummary? = withContext(Dispatchers.IO) {
        runCatching { messageApi.unreadSummary().requireData("messaging/unread-summary").toDomain() }.getOrNull()
    }

    suspend fun conversations(
        limit: Int = 20,
        cursor: Long? = null,
        updatedAfter: String? = null,
    ): Result<List<MessagingConversation>> = withContext(Dispatchers.IO) {
        runCatching {
            messageApi.conversations(limit, cursor, updatedAfter)
                .requireData("messaging/conversations")
                .map { it.toDomain() }
        }
    }

    suspend fun deleteConversation(conversationId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            messageApi.deleteConversation(conversationId)
                .requireSuccess("messaging/conversations/{conversation}")
            Unit
        }
    }

    suspend fun conversationMessages(
        conversationId: Long,
        limit: Int = 50,
        before: Long? = null,
    ): Result<List<MessagingMessage>> = withContext(Dispatchers.IO) {
        runCatching {
            messageApi.messages(conversationId = conversationId, limit = limit, before = before)
                .requireData("messaging/conversations/{conversation}/messages")
                .toMessagingMessageListFromApi()
                .sortedBy { it.id }
        }
    }

    suspend fun sendMessage(conversationId: Long, content: String): Result<MessagingMessage> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = messageApi.sendMessage(
                conversationId = conversationId,
                body = mapOf("content" to content, "type" to "text"),
            ).requireData("messaging/conversations/{conversation}/messages")
            payload.toMessagingMessage(conversationId = conversationId, fallbackContent = content)
        }
    }

    suspend fun updateMessage(
        conversationId: Long,
        messageId: Long,
        content: String,
    ): Result<MessagingMessage> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = messageApi.updateMessage(
                conversationId = conversationId,
                messageId = messageId,
                body = mapOf("content" to content, "type" to "text"),
            ).requireData("messaging/conversations/{conversation}/messages/{message}")
            payload.toMessagingMessage(conversationId = conversationId, fallbackContent = content)
        }
    }

    suspend fun deleteMessage(
        conversationId: Long,
        messageId: Long,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            messageApi.deleteMessage(
                conversationId = conversationId,
                messageId = messageId,
            ).requireSuccess("messaging/conversations/{conversation}/messages/{message}")
            Unit
        }
    }

    suspend fun restoreMessage(
        conversationId: Long,
        messageId: Long,
    ): Result<MessagingMessage> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = messageApi.restoreMessage(
                conversationId = conversationId,
                messageId = messageId,
            ).requireData("messaging/conversations/{conversation}/messages/{message}/restore")
            payload.toMessagingMessage(conversationId = conversationId, fallbackContent = "")
        }
    }

    suspend fun markConversationRead(conversationId: Long) = withContext(Dispatchers.IO) {
        runCatching { messageApi.markRead(conversationId).requireSuccess("messaging/conversations/{conversation}/read") }
    }

    suspend fun startDirectConversation(userId: Long): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            messageApi.startDirectConversation(mapOf("user_id" to userId))
                .requireData("messaging/conversations/direct")
                .conversationIdFromEnvelopeData()
        }
    }

    suspend fun searchConversations(query: String): Result<List<MessagingConversation>> = withContext(Dispatchers.IO) {
        runCatching {
            messageApi.search(query = query, limit = 20, scope = "all")
                .requireData("messaging/search")
                .toSearchConversationList()
        }
    }

    suspend fun searchMessagingUsers(query: String): Result<List<MessagingUserOption>> = withContext(Dispatchers.IO) {
        runCatching {
            messageApi.search(query = query, limit = 20, scope = "users")
                .requireData("messaging/search")
                .toSearchUserList()
        }
    }

    suspend fun refreshFeed(updatedAfter: String? = null) = withContext(Dispatchers.IO) {
        val envelope = feedApi.posts(limit = 20, cursor = null, updatedAfter = updatedAfter)
        val feedItems = envelope.requireData("feed/posts")
        db.feedDao().replaceAll(feedItems.map { it.toEntity() })
    }

    suspend fun feedPosts(
        limit: Int = 20,
        cursor: Long? = null,
        updatedAfter: String? = null,
    ): Result<FeedPostsPage> = withContext(Dispatchers.IO) {
        runCatching {
            val envelope = feedApi.posts(limit = limit, cursor = cursor, updatedAfter = updatedAfter)
            FeedPostsPage(
                items = envelope.requireData("feed/posts").map { it.toDomain() },
                meta = envelope.meta.asPaginationMeta(),
            )
        }
    }

    suspend fun refreshNotifications(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            refreshNotificationsAndUnreadCount(limit = 20).getOrThrow()
            Unit
        }
    }

    suspend fun refreshNotificationsFromPush(): Result<Int> = withContext(Dispatchers.IO) {
        refreshNotificationsAndUnreadCount(limit = 20)
    }

    suspend fun notificationsPage(
        cursor: Long? = null,
        limit: Int = 20,
    ): Result<NotificationsPage> = withContext(Dispatchers.IO) {
        runCatching {
            val envelope = notificationApi.notifications(cursor = cursor, limit = limit)
            NotificationsPage(
                items = envelope.requireData("notifications").map { it.toDomain() },
                meta = envelope.meta.asPaginationMeta(),
            )
        }
    }

    suspend fun postRead(notificationId: String) = withContext(Dispatchers.IO) {
        runCatching {
            notificationApi.read(notificationId.toLong()).requireSuccess("notifications/{id}/read")
            db.notificationDao().markRead(notificationId)
        }
    }

    suspend fun markAllNotificationsRead() = withContext(Dispatchers.IO) {
        runCatching {
            notificationApi.readAll().requireSuccess("notifications/read-all")
            db.notificationDao().markAllRead()
        }
    }

    suspend fun invoices(): Result<List<InvoiceDto>> = withContext(Dispatchers.IO) {
        runCatching { billingApi.invoices().requireData("invoices") }
    }

    suspend fun invoice(invoiceId: Long): Result<InvoiceDto> = withContext(Dispatchers.IO) {
        runCatching { billingApi.invoice(invoiceId).requireData("invoices/{invoice}") }
    }

    suspend fun invoicePayLink(invoiceId: Long): Result<InvoicePayLinkDto> = withContext(Dispatchers.IO) {
        runCatching { billingApi.payLink(invoiceId).requireData("invoices/{invoice}/pay-link") }
    }

    suspend fun invoiceVenmoLink(invoiceId: Long): Result<InvoiceVenmoLinkDto> = withContext(Dispatchers.IO) {
        runCatching { billingApi.venmoLink(invoiceId).requireData("invoices/{invoice}/venmo-link") }
    }

    suspend fun invoicePaymentStatus(invoiceId: Long): Result<InvoicePaymentStatusDto> = withContext(Dispatchers.IO) {
        runCatching { billingApi.paymentStatus(invoiceId).requireData("invoices/{invoice}/payment-status") }
    }

    suspend fun registerDevice(token: String) = withContext(Dispatchers.IO) {
        val previousToken = readStoredFcmToken()?.takeIf { it != token }
        previousToken?.let {
            runCatching {
                notificationApi.unregisterDevice(mapOf("fcm_token" to it)).requireSuccess("devices/unregister")
            }
        }
        val idempotencyKey = newIdempotencyKey("device-register")
        runCatching {
            notificationApi.registerDevice(
                idempotencyKey = idempotencyKey,
                body = mapOf(
                    "platform" to "android",
                    "fcm_token" to token,
                    "device_name" to "android-device",
                    "app_version" to "1.0.0",
                ),
            ).requireData("devices/register")
            sessionStore.writeFcmToken(token)
        }
    }

    suspend fun heartbeatDevice(token: String) = withContext(Dispatchers.IO) {
        runCatching {
            notificationApi.heartbeat(
                body = mapOf(
                    "fcm_token" to token,
                    "app_version" to "1.0.0",
                ),
            ).requireData("devices/heartbeat")
        }
    }

    suspend fun registerCurrentDeviceToken() = withContext(Dispatchers.IO) {
        val token = fetchFcmToken() ?: return@withContext
        registerDevice(token)
    }

    suspend fun heartbeatStoredDevice() = withContext(Dispatchers.IO) {
        val token = readStoredFcmToken() ?: return@withContext
        heartbeatDevice(token)
    }

    fun markNotificationPermissionPrompted() {
        sessionStore.markNotificationPermissionPrompted()
    }

    fun wasNotificationPermissionPrompted(): Boolean = sessionStore.wasNotificationPermissionPrompted()

    fun readStoredFcmToken(): String? = sessionStore.readFcmToken()

    suspend fun announcements() = withContext(Dispatchers.IO) {
        runCatching { dataApi.announcements().requireData("announcements") }
    }

    suspend fun events(from: String? = null, to: String? = null) = withContext(Dispatchers.IO) {
        runCatching { dataApi.events(from, to).requireData("events") }
    }

    suspend fun createPost(
        content: String,
        attachments: List<UploadAttachment> = emptyList(),
        mentionUserIds: List<Long> = emptyList(),
        mentionRoles: List<String> = emptyList(),
    ) = withContext(Dispatchers.IO) {
        when (val validation = AttachmentValidator.validate(attachments, AttachmentContext.Post)) {
            AttachmentValidationResult.Valid -> Unit
            is AttachmentValidationResult.Invalid -> {
                return@withContext Result.failure(IllegalArgumentException(validation.message))
            }
        }
        val idempotencyKey = newIdempotencyKey("feed-post")
        val contentBody = content.toRequestBody("text/plain".toMediaType())
        val mentionUserIdBodies = mentionUserIds
            .distinct()
            .map { it.toString().toRequestBody("text/plain".toMediaType()) }
        val mentionRoleBodies = mentionRoles
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .distinct()
            .map { it.toRequestBody("text/plain".toMediaType()) }
        val attachmentParts = attachmentPartFactory.createParts(attachments)
        runCatching {
            feedApi.createPost(
                idempotencyKey = idempotencyKey,
                content = contentBody,
                mentionUserIds = mentionUserIdBodies,
                mentionRoles = mentionRoleBodies,
                attachments = attachmentParts,
            ).requireData("feed/posts").toDomain()
        }
    }

    suspend fun updatePost(
        postId: Long,
        content: String,
        mentionUserIds: List<Long> = emptyList(),
        mentionRoles: List<String> = emptyList(),
    ) = withContext(Dispatchers.IO) {
        runCatching {
            feedApi.updatePost(
                postId = postId,
                body = mapOf(
                    "content" to content,
                    "mention_user_ids" to mentionUserIds.distinct(),
                    "mention_roles" to mentionRoles
                        .map { it.trim().lowercase() }
                        .filter { it.isNotBlank() }
                        .distinct(),
                ),
            )
                .requireData("feed/posts/{post}")
                .toDomain()
        }
    }

    suspend fun searchFeedMentions(query: String): Result<List<FeedMentionOption>> = withContext(Dispatchers.IO) {
        runCatching {
            val data = feedApi.searchMentions(query = query, limit = 10)
                .requireData("feed/mentions/search")
            data.users.map {
                val fullName = it.fullName
                    ?: listOfNotNull(it.firstName, it.lastName).joinToString(" ").ifBlank { "Member #${it.id}" }
                FeedMentionOption(
                    token = "@$fullName",
                    display = fullName,
                    userId = it.id,
                )
            } + data.roles.map {
                val role = it.name.trim().lowercase()
                FeedMentionOption(
                    token = "@$role",
                    display = it.display ?: "@$role",
                    role = role,
                )
            }
        }
    }

    suspend fun deletePost(postId: Long) = withContext(Dispatchers.IO) {
        runCatching {
            feedApi.deletePost(postId).requireSuccess("feed/posts/{post}")
        }
    }

    suspend fun likePost(postId: Long) = withContext(Dispatchers.IO) {
        runCatching {
            feedApi.likePost(postId).requireData("feed/posts/{post}/like")
        }
    }

    suspend fun unlikePost(postId: Long) = withContext(Dispatchers.IO) {
        runCatching {
            feedApi.unlikePost(postId).requireData("feed/posts/{post}/like")
        }
    }

    suspend fun createComment(
        postId: Long,
        content: String,
        replyToId: Long? = null,
        attachments: List<UploadAttachment> = emptyList(),
    ) = withContext(Dispatchers.IO) {
        when (val validation = AttachmentValidator.validate(attachments, AttachmentContext.Comment)) {
            AttachmentValidationResult.Valid -> Unit
            is AttachmentValidationResult.Invalid -> {
                return@withContext Result.failure(IllegalArgumentException(validation.message))
            }
        }
        val idempotencyKey = newIdempotencyKey("feed-comment")
        val contentBody = content.toRequestBody("text/plain".toMediaType())
        val replyBody = replyToId?.toString()?.toRequestBody("text/plain".toMediaType())
        val attachmentParts = attachmentPartFactory.createParts(attachments)

        runCatching {
            feedApi.createComment(
                postId = postId,
                idempotencyKey = idempotencyKey,
                content = contentBody,
                replyToId = replyBody,
                attachments = attachmentParts,
            ).requireData("feed/posts/{post}/comments").toDomain()
        }
    }

    suspend fun comments(
        postId: Long,
        limit: Int = 25,
        cursor: Long? = null,
        updatedAfter: String? = null,
    ): Result<FeedCommentsPage> = withContext(Dispatchers.IO) {
        runCatching {
            val envelope = feedApi.comments(postId, limit, cursor, updatedAfter)
            FeedCommentsPage(
                items = envelope.requireData("feed/posts/{post}/comments").map { it.toDomain() },
                meta = envelope.meta.asPaginationMeta(),
            )
        }
    }

    suspend fun updateComment(commentId: Long, content: String) = withContext(Dispatchers.IO) {
        runCatching {
            feedApi.updateComment(commentId, mapOf("content" to content))
                .requireData("feed/comments/{comment}")
                .toDomain()
        }
    }

    suspend fun deleteComment(commentId: Long) = withContext(Dispatchers.IO) {
        runCatching {
            feedApi.deleteComment(commentId).requireSuccess("feed/comments/{comment}")
        }
    }

    suspend fun likeComment(commentId: Long) = withContext(Dispatchers.IO) {
        runCatching {
            feedApi.likeComment(commentId).requireData("feed/comments/{comment}/like")
        }
    }

    suspend fun unlikeComment(commentId: Long) = withContext(Dispatchers.IO) {
        runCatching {
            feedApi.unlikeComment(commentId).requireData("feed/comments/{comment}/like")
        }
    }

    suspend fun notificationCache() = withContext(Dispatchers.IO) {
        db.notificationDao().all().map { it.toDomain() }
    }

    suspend fun feedCache() = withContext(Dispatchers.IO) {
        db.feedDao().all().map { it.toDomain() }
    }

    fun hasSession(): Boolean = sessionStore.readToken() != null

    fun observeSession(): StateFlow<Boolean> = sessionStore.observeSession()

    private fun persistSession(loginData: AuthLoginResponse) {
        sessionStore.writeToken(loginData.token)
    }

    private fun newIdempotencyKey(prefix: String): String = "$prefix-${UUID.randomUUID()}"

    private suspend fun refreshNotificationsAndUnreadCount(limit: Int): Result<Int> = runCatching {
        val page = notificationsPage(cursor = null, limit = limit).getOrThrow()
        db.notificationDao().replaceAll(page.items.map { it.toEntity() })
        page.items.count { !it.isRead }
    }
}

data class LoginResult(
    val success: Boolean,
    val errorMessage: String? = null,
)

data class FeedPaginationMeta(
    val cursor: Long? = null,
    val hasMore: Boolean = false,
    val updatedAfter: String? = null,
)

data class FeedPostsPage(
    val items: List<FeedPost>,
    val meta: FeedPaginationMeta,
)

data class FeedCommentsPage(
    val items: List<FeedComment>,
    val meta: FeedPaginationMeta,
)

data class NotificationsPage(
    val items: List<MobileNotification>,
    val meta: FeedPaginationMeta,
)

private fun <T> MobileEnvelope<T>.requireData(endpoint: String): T {
    if (!success) {
        throw MobileContractException(endpoint, code, message, errors)
    }

    return data ?: throw MobileContractException(
        endpoint = endpoint,
        code = "EMPTY_DATA",
        message = "Successful response did not include data.",
        errors = null,
    )
}

private fun <T> MobileEnvelope<T>.requireSuccess(endpoint: String) {
    if (!success) {
        throw MobileContractException(endpoint, code, message, errors)
    }
}

class MobileContractException(
    endpoint: String,
    code: String?,
    message: String?,
    errors: Map<String, List<String>>?,
) : IllegalStateException(
    "Contract error on $endpoint: code=${code ?: "UNKNOWN"}, message=${message ?: "No message"}, errors=${errors ?: emptyMap<String, List<String>>()}",
)

private fun Throwable.toLoginErrorMessage(): String {
    return when (this) {
        is UnknownHostException, is ConnectException, is SocketTimeoutException -> "Cannot reach the server. Check your network and API base URL."
        is HttpException -> mobileApiErrorMessage() ?: "Sign in failed with HTTP ${code()}."
        is MobileContractException -> message ?: "Server response did not match expected contract."
        else -> message ?: "Unable to sign in right now."
    }
}

private fun HttpException.mobileApiErrorMessage(): String? {
    val rawBody = response()?.errorBody()?.string() ?: return null
    return runCatching {
        val parsed = JSONObject(rawBody)
        parsed.optString("message").takeIf { it.isNotBlank() }
    }.getOrNull()
}

private fun UnreadSummaryDto.toDomain(): UnreadSummary = UnreadSummary(
    totalUnread = totalUnread,
    conversationsWithUnread = conversations,
)

private fun MobileConversationDto.toDomain(): MessagingConversation = MessagingConversation(
    id = id,
    name = name?.takeIf { it.isNotBlank() } ?: "Conversation #$id",
    type = type,
    isActive = isActive,
    lastMessageAt = lastMessageAt,
    unreadCount = unreadCount,
    participantsCount = participantsCount,
    latestMessagePreview = latestMessage?.content,
    latestSenderName = latestMessage?.sender?.fullName(),
    latestSentAt = latestMessage?.sentAt,
    participants = participants.map {
        MessagingParticipant(
            id = it.id,
            fullName = listOfNotNull(it.firstName, it.lastName).joinToString(" ").ifBlank { "Member #${it.id}" },
        )
    },
)

private fun MobileMessageSenderDto.fullName(): String =
    listOfNotNull(firstName, lastName).joinToString(" ").ifBlank { id?.let { "Member #$it" } ?: "Unknown" }

private fun Map<String, Any>.conversationIdFromEnvelopeData(): Long {
    val raw = this["conversation_id"]
        ?: throw MobileContractException("messaging/conversations/*", "MISSING_CONVERSATION_ID", "conversation_id was missing from response.", null)

    return when (raw) {
        is Number -> raw.toLong()
        is String -> raw.toLongOrNull()
        else -> null
    } ?: throw MobileContractException(
        endpoint = "messaging/conversations/*",
        code = "INVALID_CONVERSATION_ID",
        message = "conversation_id had an unexpected type.",
        errors = null,
    )
}

private fun Map<String, Any>.toMessagingMessage(conversationId: Long, fallbackContent: String): MessagingMessage {
    val messageId = when (val raw = this["id"]) {
        is Number -> raw.toLong()
        is String -> raw.toLongOrNull()
        else -> null
    } ?: -System.currentTimeMillis()

    val sentAt = (this["sent_at"] as? String).orEmpty().ifBlank { java.time.Instant.now().toString() }
    val rawContent = (this["content"] as? String).orEmpty().ifBlank { fallbackContent }
    val sender = this["sender"] as? Map<*, *>
    val senderId = when (val rawSenderId = sender?.get("id")) {
        is Number -> rawSenderId.toLong()
        is String -> rawSenderId.toLongOrNull()
        else -> null
    }
    val senderName = listOfNotNull(
        sender?.get("first_name") as? String,
        sender?.get("last_name") as? String,
    ).joinToString(" ").ifBlank { "You" }
    val isReadByMe = (this["is_read_by_me"] as? Boolean) ?: false
    val isDeleted = (this["is_deleted"] as? Boolean) ?: false
    val deletedAt = this["deleted_at"] as? String

    return MessagingMessage(
        id = messageId,
        conversationId = conversationId,
        content = rawContent,
        sentAt = sentAt,
        senderId = senderId,
        senderName = senderName,
        isReadByMe = isReadByMe,
        isDeleted = isDeleted,
        deletedAt = deletedAt,
    )
}

private fun Map<String, Any>.toMessagingMessageFromApi(): MessagingMessage {
    val conversationId = when (val raw = this["conversation_id"]) {
        is Number -> raw.toLong()
        is String -> raw.toLongOrNull()
        else -> null
    } ?: -1L
    val fallbackContent = (this["content"] as? String).orEmpty()
    return this.toMessagingMessage(conversationId = conversationId, fallbackContent = fallbackContent)
}

private fun Any.toMessagingMessageListFromApi(): List<MessagingMessage> {
    val rawMessages: List<Map<String, Any>> = when (this) {
        is List<*> -> this.mapNotNull { it.asStringAnyMap() }
        is Map<*, *> -> {
            val messagesNested = this["messages"]
            val dataNested = this["data"]
            val itemsNested = this["items"]
            when {
                messagesNested is List<*> -> messagesNested.mapNotNull { it.asStringAnyMap() }
                dataNested is List<*> -> dataNested.mapNotNull { it.asStringAnyMap() }
                itemsNested is List<*> -> itemsNested.mapNotNull { it.asStringAnyMap() }
                messagesNested is Map<*, *> && messagesNested.isLikelyMessageObject() -> listOfNotNull(messagesNested.asStringAnyMap())
                dataNested is Map<*, *> && dataNested.isLikelyMessageObject() -> listOfNotNull(dataNested.asStringAnyMap())
                this.isLikelyMessageObject() -> listOfNotNull(this.asStringAnyMap())
                else -> emptyList()
            }
        }
        else -> emptyList()
    }
    return rawMessages.map { it.toMessagingMessageFromApi() }
}

private fun Map<*, *>.isLikelyMessageObject(): Boolean =
    containsKey("id") && (containsKey("conversation_id") || containsKey("sent_at") || containsKey("content"))

private fun Any?.asStringAnyMap(): Map<String, Any>? {
    val raw = this as? Map<*, *> ?: return null
    return raw.entries
        .mapNotNull { (key, value) ->
            val k = key as? String ?: return@mapNotNull null
            val v = value ?: return@mapNotNull null
            k to v
        }
        .toMap()
}

private fun Map<String, Any>.toSearchConversationList(): List<MessagingConversation> {
    val rawConversations = this["conversations"] as? List<*> ?: return emptyList()
    return rawConversations.mapNotNull { item ->
        val map = item as? Map<*, *> ?: return@mapNotNull null
        val id = when (val raw = map["id"]) {
            is Number -> raw.toLong()
            is String -> raw.toLongOrNull()
            else -> null
        } ?: return@mapNotNull null

        val name = (map["name"] as? String).orEmpty().ifBlank { "Conversation #$id" }
        val type = (map["type"] as? String).orEmpty().ifBlank { "group" }
        val participantsCount = when (val rawCount = map["participants_count"]) {
            is Number -> rawCount.toInt()
            is String -> rawCount.toIntOrNull()
            else -> null
        } ?: 0

        MessagingConversation(
            id = id,
            name = name,
            type = type,
            isActive = (map["is_active"] as? Boolean) ?: true,
            lastMessageAt = map["last_message_at"] as? String,
            unreadCount = 0,
            participantsCount = participantsCount,
            latestMessagePreview = null,
            latestSenderName = null,
            latestSentAt = null,
            participants = emptyList(),
        )
    }
}

private fun Map<String, Any>.toSearchUserList(): List<MessagingUserOption> {
    val buckets = listOf("users", "members", "participants", "recipients")
    val result = LinkedHashMap<Long, MessagingUserOption>()
    buckets.forEach { key ->
        val list = this[key] as? List<*> ?: return@forEach
        list.forEach { raw ->
            val map = raw as? Map<*, *> ?: return@forEach
            val id = when (val rawId = map["id"] ?: map["user_id"]) {
                is Number -> rawId.toLong()
                is String -> rawId.toLongOrNull()
                else -> null
            } ?: return@forEach
            val first = map["first_name"] as? String
            val last = map["last_name"] as? String
            val fullName = (map["full_name"] as? String)
                .orEmpty()
                .ifBlank { listOfNotNull(first, last).joinToString(" ").ifBlank { map["name"] as? String ?: "Member #$id" } }
            val roles = when (val rawRoles = map["roles"]) {
                is List<*> -> rawRoles.mapNotNull { it?.toString()?.trim()?.lowercase() }.filter { it.isNotBlank() }
                is String -> rawRoles.split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }
                else -> emptyList()
            }
            result[id] = MessagingUserOption(id = id, fullName = fullName, roles = roles)
        }
    }
    return result.values.toList()
}

private fun FeedPostDto.toEntity(): FeedPostEntity = FeedPostEntity(
    id = id,
    uuid = uuid,
    isPinned = isPinned,
    authorName = listOfNotNull(author.firstName, author.lastName).joinToString(" ").ifBlank { "Unknown" },
    body = content,
    createdAt = createdAt,
    updatedAt = updatedAt,
    likesCount = likesCount,
    commentsCount = commentsCount,
    likedByMe = likedByMe,
    canEdit = canEdit,
    canDelete = canDelete,
    attachmentsJson = attachments.toJsonString(),
)

private fun FeedPostEntity.toDomain(): FeedPost = FeedPost(
    id = id,
    uuid = uuid,
    authorName = authorName,
    body = body,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isPinned = isPinned,
    likesCount = likesCount,
    commentsCount = commentsCount,
    likedByMe = likedByMe,
    canEdit = canEdit,
    canDelete = canDelete,
    audienceType = "all",
    audienceRoles = emptyList(),
    audienceUsers = emptyList(),
    attachments = attachmentsJson.asAttachmentList(),
)

private fun FeedPostDto.toDomain(): FeedPost = FeedPost(
    id = id,
    uuid = uuid,
    authorName = listOfNotNull(author.firstName, author.lastName).joinToString(" ").ifBlank { "Unknown" },
    body = content,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isPinned = isPinned,
    likesCount = likesCount,
    commentsCount = commentsCount,
    likedByMe = likedByMe,
    canEdit = canEdit,
    canDelete = canDelete,
    audienceType = audienceType ?: "all",
    audienceRoles = audienceRoles.orEmpty(),
    audienceUsers = audienceUsers.orEmpty(),
    attachments = attachments.map { it.toDomain() },
)

private fun FeedCommentDto.toDomain(): FeedComment = FeedComment(
    id = id,
    postId = postId,
    replyToId = replyToId,
    content = content,
    authorName = listOfNotNull(author.firstName, author.lastName).joinToString(" ").ifBlank { "Unknown" },
    createdAt = createdAt,
    likesCount = likesCount,
    likedByMe = likedByMe,
    canEdit = canEdit,
    canDelete = canDelete,
    attachments = attachments.map { it.toDomain() },
    replies = replies.map { it.toDomain() },
)

private fun FeedAttachmentDto.toDomain() = org.ichoose.app.core.model.FeedAttachment(
    id = id,
    position = position,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    thumbnailUrl = thumbnailUrl,
    mediumUrl = mediumUrl,
    originalUrl = originalUrl,
)

private fun List<FeedAttachmentDto>.toJsonString(): String {
    val array = org.json.JSONArray()
    forEach { attachment ->
        array.put(
            org.json.JSONObject()
                .put("id", attachment.id)
                .put("position", attachment.position)
                .put("mime_type", attachment.mimeType)
                .put("size_bytes", attachment.sizeBytes)
                .put("thumbnail_url", attachment.thumbnailUrl)
                .put("medium_url", attachment.mediumUrl)
                .put("original_url", attachment.originalUrl),
        )
    }
    return array.toString()
}

private fun String.asAttachmentList(): List<org.ichoose.app.core.model.FeedAttachment> {
    if (isBlank()) return emptyList()
    return runCatching {
        val array = org.json.JSONArray(this)
        buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                add(
                    org.ichoose.app.core.model.FeedAttachment(
                        id = item.optLong("id"),
                        position = item.optInt("position"),
                        mimeType = item.optString("mime_type"),
                        sizeBytes = item.optLong("size_bytes"),
                        thumbnailUrl = item.optString("thumbnail_url").ifBlank { null },
                        mediumUrl = item.optString("medium_url").ifBlank { null },
                        originalUrl = item.optString("original_url").ifBlank { null },
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun Any?.asPaginationMeta(): FeedPaginationMeta {
    val map = this as? Map<*, *> ?: return FeedPaginationMeta()
    val cursor = when (val raw = map["cursor"]) {
        is Number -> raw.toLong()
        is String -> raw.toLongOrNull()
        else -> null
    }
    val hasMore = (map["has_more"] as? Boolean) ?: false
    val updatedAfter = map["updated_after"] as? String
    return FeedPaginationMeta(cursor = cursor, hasMore = hasMore, updatedAfter = updatedAfter)
}

private fun MobileNotificationDto.toEntity(): NotificationEntity = NotificationEntity(
    id = id.toString(),
    title = title,
    body = body,
    createdAt = createdAt,
    deepLink = deepLink.orEmpty(),
    isRead = isRead,
)

private fun MobileNotificationDto.toDomain(): MobileNotification = MobileNotification(
    id = id.toString(),
    title = title,
    body = body,
    createdAt = createdAt,
    deepLink = deepLink.orEmpty(),
    isRead = isRead,
)

private fun MobileNotification.toEntity(): NotificationEntity = NotificationEntity(
    id = id,
    title = title,
    body = body,
    createdAt = createdAt,
    deepLink = deepLink,
    isRead = isRead,
)

private fun NotificationEntity.toDomain(): MobileNotification = MobileNotification(
    id = id,
    title = title,
    body = body,
    createdAt = createdAt,
    deepLink = deepLink,
    isRead = isRead,
)

private fun org.ichoose.app.core.network.MobileUserDto.toDomainIdentity(): ProfileIdentity = ProfileIdentity(
    id = id,
    fullName = listOfNotNull(firstName, lastName).joinToString(" ").ifBlank { "Unknown User" },
    email = email.orEmpty(),
    familyId = familyId,
    roles = roles,
)

private fun NotificationPreferencesResponseDto.toDomainSettings(): ProfileNotificationSettings {
    val prefs = notificationPreferences.preferences.ifEmpty {
        mapOf(
            "message" to true,
            "feed" to true,
            "invoice" to true,
            "payment" to true,
            "announcement" to true,
            "event" to true,
        )
    }
    return ProfileNotificationSettings(
        preferences = prefs,
        quietHoursStart = notificationPreferences.quietHoursStart ?: "08:00",
        quietHoursEnd = notificationPreferences.quietHoursEnd ?: "20:00",
        quietHoursTimezone = notificationPreferences.quietHoursTimezone ?: "UTC",
    )
}

private suspend fun fetchFcmToken(): String? = suspendCancellableCoroutine { continuation ->
    FirebaseMessaging.getInstance().token.addOnCompleteListener { task: Task<String> ->
        if (!continuation.isActive) return@addOnCompleteListener
        continuation.resume(if (task.isSuccessful) task.result else null)
    }
}
