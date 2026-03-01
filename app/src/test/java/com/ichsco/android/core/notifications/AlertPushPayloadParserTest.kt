package org.ichoose.app.core.notifications

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AlertPushPayloadParserTest {

    @Test
    fun `parse uses fallback deep link for unknown host`() {
        val parsed = AlertPushPayloadParser.parse(
            data = mapOf(
                "notification_id" to "123",
                "title" to "New message",
                "body" to "You have a message",
                "deep_link" to "app://admin",
            ),
        )

        assertThat(parsed).isNotNull()
        assertThat(parsed!!.deepLink).isEqualTo(AlertNotificationContract.FALLBACK_DEEP_LINK)
    }

    @Test
    fun `parse accepts allowed app deep link`() {
        val parsed = AlertPushPayloadParser.parse(
            data = mapOf(
                "notification_id" to "456",
                "title" to "Invoice",
                "body" to "Payment due",
                "deep_link" to "app://billing/invoice/10",
                "type" to "invoice",
            ),
        )

        assertThat(parsed).isNotNull()
        assertThat(parsed!!.deepLink).isEqualTo("app://billing/invoice/10")
        assertThat(parsed.type).isEqualTo("invoice")
    }

    @Test
    fun `parse returns null when title and body are empty`() {
        val parsed = AlertPushPayloadParser.parse(
            data = mapOf("notification_id" to "999"),
        )

        assertThat(parsed).isNull()
    }

    @Test
    fun `parse infers message thread deep link when deep_link is missing`() {
        val parsed = AlertPushPayloadParser.parse(
            data = mapOf(
                "title" to "New message",
                "body" to "You have a new message",
                "type" to "message_received",
                "conversation_id" to "42",
            ),
        )

        assertThat(parsed).isNotNull()
        assertThat(parsed!!.deepLink).isEqualTo("app://messages/conversation/42")
    }

    @Test
    fun `parse infers feed post deep link from type and post id`() {
        val parsed = AlertPushPayloadParser.parse(
            data = mapOf(
                "title" to "New comment",
                "body" to "Someone commented on your post",
                "type" to "feed_comment",
                "post_id" to "77",
            ),
        )

        assertThat(parsed).isNotNull()
        assertThat(parsed!!.deepLink).isEqualTo("app://feed/post/77")
    }

    @Test
    fun `parse falls back to notifications for alert type when deep_link is invalid`() {
        val parsed = AlertPushPayloadParser.parse(
            data = mapOf(
                "title" to "Announcement",
                "body" to "Please review updates",
                "type" to "alert",
                "deep_link" to "https://example.com/alerts",
            ),
        )

        assertThat(parsed).isNotNull()
        assertThat(parsed!!.deepLink).isEqualTo(AlertNotificationContract.FALLBACK_DEEP_LINK)
    }

    @Test
    fun `parse supports dot-style message type`() {
        val parsed = AlertPushPayloadParser.parse(
            data = mapOf(
                "title" to "Message",
                "body" to "New message received",
                "type" to "message.received",
                "conversation_id" to "88",
            ),
        )

        assertThat(parsed).isNotNull()
        assertThat(parsed!!.deepLink).isEqualTo("app://messages/conversation/88")
    }

    @Test
    fun `parse supports dot-style invoice reminder type`() {
        val parsed = AlertPushPayloadParser.parse(
            data = mapOf(
                "title" to "Invoice reminder",
                "body" to "Invoice due soon",
                "type" to "invoice.reminder",
                "invoice_id" to "15",
            ),
        )

        assertThat(parsed).isNotNull()
        assertThat(parsed!!.deepLink).isEqualTo("app://billing/invoice/15")
    }

    @Test
    fun `parse supports dot-style feed tag role type`() {
        val parsed = AlertPushPayloadParser.parse(
            data = mapOf(
                "title" to "Tagged post",
                "body" to "You were tagged by role",
                "type" to "feed.post.tag.role",
                "post_id" to "112",
            ),
        )

        assertThat(parsed).isNotNull()
        assertThat(parsed!!.deepLink).isEqualTo("app://feed/post/112")
    }

    @Test
    fun `parse falls back to alerts route for dot-style announcement and event types`() {
        val announcement = AlertPushPayloadParser.parse(
            data = mapOf(
                "title" to "Announcement",
                "body" to "Read the latest announcement",
                "type" to "announcement.new",
            ),
        )
        val event = AlertPushPayloadParser.parse(
            data = mapOf(
                "title" to "Event updated",
                "body" to "Schedule changed",
                "type" to "event.updated",
            ),
        )

        assertThat(announcement).isNotNull()
        assertThat(event).isNotNull()
        assertThat(announcement!!.deepLink).isEqualTo(AlertNotificationContract.FALLBACK_DEEP_LINK)
        assertThat(event!!.deepLink).isEqualTo(AlertNotificationContract.FALLBACK_DEEP_LINK)
    }
}
