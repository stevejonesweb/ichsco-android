package org.ichoose.app.core.network

import com.google.common.truth.Truth.assertThat
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Test

class VersionInterceptorTest {
    @Test
    fun addsApiVersionHeader() {
        val server = MockWebServer()
        server.enqueue(MockResponse().setBody("{}"))

        val client = OkHttpClient.Builder()
            .addInterceptor(VersionInterceptor("mobile-v1"))
            .build()

        client.newCall(Request.Builder().url(server.url("/")).build()).execute()

        val request = server.takeRequest()
        assertThat(request.getHeader("X-API-Version")).isEqualTo("mobile-v1")
        server.shutdown()
    }
}
