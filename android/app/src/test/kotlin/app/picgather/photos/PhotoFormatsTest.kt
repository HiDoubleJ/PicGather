package app.picgather.photos

import app.picgather.core.model.MimeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** AC-10: 계약(Asset v2)에 있는 사진 MIME만 올린다. */
class PhotoFormatsTest {
    @Test
    fun contractImageTypesAreSupported() {
        assertEquals(MimeType.IMAGE_JPEG, PhotoFormats.contractMimeType("image/jpeg"))
        assertEquals(MimeType.IMAGE_HEIC, PhotoFormats.contractMimeType("image/heic"))
        assertEquals(MimeType.IMAGE_PNG, PhotoFormats.contractMimeType("image/png"))
        assertEquals(MimeType.IMAGE_WEBP, PhotoFormats.contractMimeType("IMAGE/WEBP"))
    }

    @Test
    fun otherTypesAreUnsupported() {
        listOf("image/gif", "image/x-adobe-dng", "image/avif", "image/heif", "video/mp4", "", null).forEach {
            assertNull(it, PhotoFormats.contractMimeType(it))
        }
    }
}
