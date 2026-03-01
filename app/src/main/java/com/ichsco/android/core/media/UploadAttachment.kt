package org.ichoose.app.core.media

data class UploadAttachment(
    val uriString: String,
    val displayName: String,
    val mimeType: String?,
    val sizeBytes: Long,
)

enum class AttachmentContext {
    Post,
    Comment,
}
