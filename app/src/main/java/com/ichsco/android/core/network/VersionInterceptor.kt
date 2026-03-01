package org.ichoose.app.core.network

import okhttp3.Interceptor
import okhttp3.Response

class VersionInterceptor(private val version: String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .addHeader("X-API-Version", version)
            .addHeader("Accept", "application/json")
            .build()
        return chain.proceed(request)
    }
}
