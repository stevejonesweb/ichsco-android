package org.ichoose.app.core.notifications

import java.net.URI

data class AlertPushPayload(
    val notificationId: String?,
    val title: String,
    val body: String,
    val deepLink: String,
    val type: String,
)

object AlertPushPayloadParser {
    private val allowedHosts = setOf("feed", "messages", "billing", "notifications")

    fun parse(
        data: Map<String, String>,
        fallbackTitle: String? = null,
        fallbackBody: String? = null,
    ): AlertPushPayload? {
        val title = data["title"]?.trim().orEmpty().ifBlank { fallbackTitle.orEmpty().trim() }
        val body = data["body"]?.trim().orEmpty().ifBlank { fallbackBody.orEmpty().trim() }
        if (title.isBlank() && body.isBlank()) return null

        val notificationId = data["notification_id"]?.trim()?.takeIf { it.isNotBlank() }
        val type = data["type"]?.trim()?.takeIf { it.isNotBlank() } ?: "general"
        val deepLink = resolveDeepLink(raw = data["deep_link"], type = type, data = data)

        return AlertPushPayload(
            notificationId = notificationId,
            title = title,
            body = body,
            deepLink = deepLink,
            type = type,
        )
    }

    private fun resolveDeepLink(raw: String?, type: String, data: Map<String, String>): String {
        val sanitized = sanitizeDeepLink(raw)
        if (sanitized != AlertNotificationContract.FALLBACK_DEEP_LINK) return sanitized
        return inferDeepLink(type = type, data = data)
    }

    private fun inferDeepLink(type: String, data: Map<String, String>): String {
        val normalizedType = type.trim().lowercase()
        return when {
            normalizedType.contains("message") -> {
                val conversationId = extractId(data, "conversation_id", "conversationId")
                if (conversationId != null) "app://messages/conversation/$conversationId" else "app://messages"
            }

            normalizedType.contains("invoice") || normalizedType.contains("payment") -> {
                val invoiceId = extractId(data, "invoice_id", "invoiceId")
                if (invoiceId != null) "app://billing/invoice/$invoiceId" else "app://billing"
            }

            normalizedType.contains("feed") ||
                normalizedType.contains("post") ||
                normalizedType.contains("comment") ||
                normalizedType.contains("reply") ||
                normalizedType.contains("mention") ||
                normalizedType.contains("tag") -> {
                val postId = extractId(data, "post_id", "postId")
                if (postId != null) "app://feed/post/$postId" else "app://feed"
            }

            normalizedType.contains("alert") ||
                normalizedType.contains("announcement") ||
                normalizedType.contains("event") ||
                normalizedType.contains("notification") -> AlertNotificationContract.FALLBACK_DEEP_LINK

            else -> AlertNotificationContract.FALLBACK_DEEP_LINK
        }
    }

    private fun extractId(data: Map<String, String>, vararg keys: String): Long? {
        val allKeys = keys.toList() + keys.map { "meta.$it" }
        for (key in allKeys) {
            val value = data[key]?.trim().orEmpty()
            if (value.isNotBlank()) {
                val parsed = value.toLongOrNull()
                if (parsed != null) return parsed
            }
        }
        return null
    }

    fun sanitizeDeepLink(raw: String?): String {
        val candidate = raw?.trim().orEmpty()
        if (candidate.isBlank()) return AlertNotificationContract.FALLBACK_DEEP_LINK
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return AlertNotificationContract.FALLBACK_DEEP_LINK
        if (uri.scheme != "app") return AlertNotificationContract.FALLBACK_DEEP_LINK
        if (uri.host !in allowedHosts) return AlertNotificationContract.FALLBACK_DEEP_LINK
        return candidate
    }
}
