package org.ichoose.app.app

import org.ichoose.app.core.auth.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

class AuthHeaderInterceptor(private val sessionStore: SessionManager) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = sessionStore.readToken()
        val request = if (token.isNullOrBlank()) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(request)
    }
}
