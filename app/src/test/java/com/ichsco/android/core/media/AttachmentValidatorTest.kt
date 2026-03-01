package org.ichoose.app.core.media

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AttachmentValidatorTest {
    @Test
    fun acceptsValidPostAttachments() {
        val result = AttachmentValidator.validate(
            attachments = listOf(
                UploadAttachment(
                    uriString = "content://media/1",
                    displayName = "a.jpg",
                    mimeType = "image/jpeg",
                    sizeBytes = 2_048,
                ),
            ),
            context = AttachmentContext.Post,
        )

        assertThat(result).isEqualTo(AttachmentValidationResult.Valid)
    }

    @Test
    fun rejectsAttachmentOverCommentLimit() {
        val attachments = (1..5).map {
            UploadAttachment(
                uriString = "content://media/$it",
                displayName = "image_$it.jpg",
                mimeType = "image/jpeg",
                sizeBytes = 2_048,
            )
        }

        val result = AttachmentValidator.validate(attachments, AttachmentContext.Comment)

        assertThat(result is AttachmentValidationResult.Invalid).isTrue()
    }

    @Test
    fun rejectsInvalidMimeAndSize() {
        val result = AttachmentValidator.validate(
            attachments = listOf(
                UploadAttachment(
                    uriString = "content://media/1",
                    displayName = "bad.gif",
                    mimeType = "image/gif",
                    sizeBytes = 25 * 1024 * 1024,
                ),
            ),
            context = AttachmentContext.Post,
        )

        assertThat(result is AttachmentValidationResult.Invalid).isTrue()
    }
}
