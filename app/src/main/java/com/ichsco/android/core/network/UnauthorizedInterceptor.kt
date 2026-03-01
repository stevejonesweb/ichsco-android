package org.ichoose.app.core.network

import org.ichoose.app.core.auth.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

class UnauthorizedInterceptor(
    private val sessionStore: SessionManager,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.code == 401 && sessionStore.readToken() != null) {
            sessionStore.clear()
        }
        return response
    }
}
