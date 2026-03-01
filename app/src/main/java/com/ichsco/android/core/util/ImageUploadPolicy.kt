package org.ichoose.app.core.util

object ImageUploadPolicy {
    val acceptedMimeTypes: Set<String> = setOf(
        "image/jpeg",
        "image/png",
        "image/webp",
        "image/heic",
        "image/heif",
    )

    const val maxBytesPerFile: Long = 10L * 1024L * 1024L
    const val maxPostImages: Int = 10
    const val maxCommentImages: Int = 4

    fun isAllowed(mimeType: String?, sizeBytes: Long): Boolean {
        if (mimeType.isNullOrBlank() || mimeType !in acceptedMimeTypes) return false
        return sizeBytes in 1..maxBytesPerFile
    }
}
