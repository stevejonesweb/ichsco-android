package org.ichoose.app.core.media

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source

class AttachmentPartFactory(
    private val contentResolver: ContentResolver,
) {
    fun createParts(attachments: List<UploadAttachment>): List<MultipartBody.Part> {
        return attachments.mapIndexed { index, attachment ->
            val uri = Uri.parse(attachment.uriString)
            val requestBody = ContentUriRequestBody(
                contentResolver = contentResolver,
                uri = uri,
                mimeType = normalizeMimeType(attachment.mimeType),
                sizeBytes = attachment.sizeBytes,
            )

            MultipartBody.Part.createFormData(
                name = "attachments[$index]",
                filename = attachment.displayName.ifBlank { fallbackDisplayName(index) },
                body = requestBody,
            )
        }
    }

    fun fromUris(uris: List<Uri>): List<UploadAttachment> {
        return uris.mapIndexed { index, uri ->
            val metadata = readMetadata(uri)
            UploadAttachment(
                uriString = uri.toString(),
                displayName = metadata.displayName ?: fallbackDisplayName(index),
                mimeType = normalizeMimeType(metadata.mimeType),
                sizeBytes = metadata.sizeBytes ?: -1,
            )
        }
    }

    private fun fallbackDisplayName(index: Int): String = "image_${index + 1}.jpg"

    private fun normalizeMimeType(mimeType: String?): String? {
        if (mimeType == null) return null
        return when (mimeType.lowercase()) {
            "image/jpg" -> "image/jpeg"
            else -> mimeType.lowercase()
        }
    }

    private fun readMetadata(uri: Uri): AttachmentMetadata {
        val mime = contentResolver.getType(uri)
        var name: String? = null
        var size: Long? = null

        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIndex >= 0) {
                        name = cursor.getString(nameIndex)
                    }
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        size = cursor.getLong(sizeIndex)
                    }
                }
            }

        return AttachmentMetadata(
            displayName = name,
            mimeType = mime,
            sizeBytes = size,
        )
    }
}

private data class AttachmentMetadata(
    val displayName: String?,
    val mimeType: String?,
    val sizeBytes: Long?,
)

private class ContentUriRequestBody(
    private val contentResolver: ContentResolver,
    private val uri: Uri,
    private val mimeType: String?,
    private val sizeBytes: Long,
) : RequestBody() {
    override fun contentType() = (mimeType ?: "application/octet-stream").toMediaTypeOrNull()

    override fun contentLength(): Long = sizeBytes.takeIf { it > 0 } ?: -1L

    override fun writeTo(sink: BufferedSink) {
        contentResolver.openInputStream(uri)?.use { input ->
            sink.writeAll(input.source())
        } ?: throw IllegalStateException("Unable to open attachment URI for upload.")
    }
}
