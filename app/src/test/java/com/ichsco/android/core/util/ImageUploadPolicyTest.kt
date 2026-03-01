package org.ichoose.app.core.util

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ImageUploadPolicyTest {
    @Test
    fun allowsSupportedMimeAndSize() {
        val allowed = ImageUploadPolicy.isAllowed("image/jpeg", 1024)
        assertThat(allowed).isTrue()
    }

    @Test
    fun rejectsUnsupportedMime() {
        val allowed = ImageUploadPolicy.isAllowed("application/pdf", 1024)
        assertThat(allowed).isFalse()
    }

    @Test
    fun rejectsTooLarge() {
        val allowed = ImageUploadPolicy.isAllowed("image/png", ImageUploadPolicy.maxBytesPerFile + 1)
        assertThat(allowed).isFalse()
    }
}
