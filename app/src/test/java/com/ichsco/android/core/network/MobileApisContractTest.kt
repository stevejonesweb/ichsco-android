package org.ichoose.app.core.network

import com.google.common.truth.Truth.assertThat
import com.squareup.moshi.Moshi
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class MobileApisContractTest {
    @Test
    fun registerDeviceSendsIdempotencyKeyHeader() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setBody("{\"success\":true,\"data\":{\"id\":1,\"is_active\":true},\"meta\":{}}"))

        val api = retrofit(server).create(NotificationApi::class.java)
        api.registerDevice(
            idempotencyKey = "device-register-key",
            body = mapOf(
                "fcm_token" to "token-abc",
                "platform" to "android",
            ),
        )

        val request = server.takeRequest()
        assertThat(request.getHeader("Idempotency-Key")).isEqualTo("device-register-key")
        server.shutdown()
    }

    @Test
    fun feedPostsIncludesUpdatedAfterQuery() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setBody("{\"success\":true,\"data\":[],\"meta\":{}}"))

        val api = retrofit(server).create(FeedApi::class.java)
        api.posts(limit = 20, cursor = 99, updatedAfter = "2026-02-25T00:00:00+00:00")

        val request = server.takeRequest()
        assertThat(request.requestUrl?.queryParameter("updated_after")).isEqualTo("2026-02-25T00:00:00+00:00")
        assertThat(request.requestUrl?.queryParameter("cursor")).isEqualTo("99")
        assertThat(request.requestUrl?.queryParameter("limit")).isEqualTo("20")
        server.shutdown()
    }

    @Test
    fun createPostUsesMultipartBody() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse().setBody(
                "{\"success\":true,\"data\":{\"id\":1,\"uuid\":\"u\",\"content\":\"text\",\"is_pinned\":false,\"created_at\":\"2026-02-25T00:00:00+00:00\",\"updated_at\":\"2026-02-25T00:00:00+00:00\",\"author\":{\"id\":1,\"first_name\":\"A\",\"last_name\":\"B\"},\"likes_count\":0,\"comments_count\":0,\"liked_by_me\":false,\"can_edit\":false,\"can_delete\":false,\"attachments\":[]},\"meta\":{}}",
            ),
        )

        val api = retrofit(server).create(FeedApi::class.java)
        api.createPost(
            idempotencyKey = "feed-key",
            content = "Hello".toRequestBody(),
            attachments = emptyList(),
        )

        val request = server.takeRequest()
        assertThat(request.getHeader("Idempotency-Key")).isEqualTo("feed-key")
        assertThat(request.getHeader("Content-Type")).contains("multipart/form-data")
        server.shutdown()
    }

    @Test
    fun createCommentSendsIndexedAttachmentPartName() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse().setBody(
                "{\"success\":true,\"data\":{\"id\":11,\"post_id\":1,\"reply_to_id\":null,\"content\":\"text\",\"created_at\":\"2026-02-25T00:00:00+00:00\",\"updated_at\":\"2026-02-25T00:00:00+00:00\",\"author\":{\"id\":1,\"first_name\":\"A\",\"last_name\":\"B\"},\"likes_count\":0,\"liked_by_me\":false,\"can_edit\":false,\"can_delete\":false,\"attachments\":[],\"replies\":[]},\"meta\":{}}",
            ),
        )

        val api = retrofit(server).create(FeedApi::class.java)
        val attachment = MultipartBody.Part.createFormData(
            "attachments[0]",
            "photo.jpg",
            "x".toRequestBody("image/jpeg".toMediaType()),
        )
        api.createComment(
            postId = 1,
            idempotencyKey = "comment-key",
            content = "Hi".toRequestBody(),
            attachments = listOf(attachment),
        )

        val request = server.takeRequest()
        assertThat(request.getHeader("Content-Type")).contains("multipart/form-data")
        assertThat(request.body.readUtf8()).contains("name=\"attachments[0]\"")
        server.shutdown()
    }

    private fun retrofit(server: MockWebServer): Retrofit = Retrofit.Builder()
        .baseUrl(server.url("/"))
        .client(OkHttpClient.Builder().addInterceptor(VersionInterceptor("mobile-v1")).build())
        .addConverterFactory(MoshiConverterFactory.create(Moshi.Builder().build()))
        .build()
}
