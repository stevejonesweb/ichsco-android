package org.ichoose.app.core.network

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MobileEnvelope<T>(
    val success: Boolean,
    val data: T? = null,
    // Laravel may serialize an empty PHP array as [] instead of {}.
    // Keep this flexible so both shapes parse safely.
    val meta: Any? = null,
    val code: String? = null,
    val message: String? = null,
    val errors: Map<String, List<String>>? = null,
)
