package org.ichoose.app.core.media

import org.ichoose.app.core.util.ImageUploadPolicy

object AttachmentValidator {
    fun validate(
        attachments: List<UploadAttachment>,
        context: AttachmentContext,
    ): AttachmentValidationResult {
        val maxCount = when (context) {
            AttachmentContext.Post -> ImageUploadPolicy.maxPostImages
            AttachmentContext.Comment -> ImageUploadPolicy.maxCommentImages
        }

        if (attachments.size > maxCount) {
            return AttachmentValidationResult.Invalid("You can attach up to $maxCount images.")
        }

        val firstInvalid = attachments.firstOrNull { attachment ->
            !ImageUploadPolicy.isAllowed(normalizeMimeType(attachment.mimeType), attachment.sizeBytes)
        }

        if (firstInvalid != null) {
            return AttachmentValidationResult.Invalid(
                "${firstInvalid.displayName} is not a supported image or exceeds 10 MB.",
            )
        }

        return AttachmentValidationResult.Valid
    }

    private fun normalizeMimeType(mimeType: String?): String? {
        if (mimeType == null) return null
        return when (mimeType.lowercase()) {
            "image/jpg" -> "image/jpeg"
            else -> mimeType.lowercase()
        }
    }
}

sealed interface AttachmentValidationResult {
    data object Valid : AttachmentValidationResult

    data class Invalid(val message: String) : AttachmentValidationResult
}
