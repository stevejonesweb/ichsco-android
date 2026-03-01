package org.ichoose.app.core.network

import com.google.common.truth.Truth.assertThat
import org.ichoose.app.core.auth.SessionManager
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Test

class UnauthorizedInterceptorTest {
    @Test
    fun clearsSessionOnUnauthorizedResponse() {
        val session = FakeSessionManager(token = "token-123")
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(401).setBody("{}"))

        val client = OkHttpClient.Builder()
            .addInterceptor(UnauthorizedInterceptor(session))
            .build()

        client.newCall(Request.Builder().url(server.url("/api/mobile/feed/posts")).build()).execute()

        assertThat(session.cleared).isTrue()
        assertThat(session.readToken()).isNull()
        server.shutdown()
    }

    @Test
    fun doesNotClearSessionWhenRequestSucceeds() {
        val session = FakeSessionManager(token = "token-123")
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(200).setBody("{}"))

        val client = OkHttpClient.Builder()
            .addInterceptor(UnauthorizedInterceptor(session))
            .build()

        client.newCall(Request.Builder().url(server.url("/api/mobile/feed/posts")).build()).execute()

        assertThat(session.cleared).isFalse()
        assertThat(session.readToken()).isEqualTo("token-123")
        server.shutdown()
    }
}

private class FakeSessionManager(token: String?) : SessionManager {
    private var tokenValue: String? = token
    var cleared: Boolean = false

    override fun readToken(): String? = tokenValue

    override fun clear() {
        tokenValue = null
        cleared = true
    }
}
