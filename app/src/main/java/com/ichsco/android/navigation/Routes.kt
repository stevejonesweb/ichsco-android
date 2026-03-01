package org.ichoose.app.navigation

import android.net.Uri

object Routes {
    const val Auth = "auth"
    const val Feed = "feed"
    const val FeedThreadRoute = "feed/post/{postId}"
    const val Messaging = "messaging"
    const val MessagingThreadRoute = "messaging/conversation/{conversationId}?title={title}"
    const val Billing = "billing"
    const val BillingInvoiceRoute = "billing/invoice/{invoiceId}?payment_return={paymentReturn}&autopay={autopay}"
    const val Notifications = "notifications"
    const val Profile = "profile"

    fun billingInvoice(
        invoiceId: Long,
        paymentReturn: Boolean = false,
        autopay: Boolean = false,
    ): String = "billing/invoice/$invoiceId?payment_return=$paymentReturn&autopay=$autopay"

    fun feedThread(postId: Long): String = "feed/post/$postId"

    fun messagingThread(conversationId: Long, title: String? = null): String {
        val encodedTitle = Uri.encode(title.orEmpty())
        return "messaging/conversation/$conversationId?title=$encodedTitle"
    }
}
