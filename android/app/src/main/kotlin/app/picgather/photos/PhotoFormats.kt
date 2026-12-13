package app.picgather.photos

import app.picgather.core.model.MimeType
import app.picgather.core.model.value

/** MediaStore MIME → Asset v2 계약 MIME. 계약에 없는 사진 형식(GIF, DNG, AVIF, HEIF 등)은 null = 지원하지 않음 (OOS-7). */
object PhotoFormats {
    private val PHOTO_TYPES = MimeType.entries.filter { it.value.startsWith("image/") }

    fun contractMimeType(mediaStoreMimeType: String?): MimeType? {
        val normalized = mediaStoreMimeType?.trim()?.lowercase() ?: return null
        return PHOTO_TYPES.firstOrNull { it.value == normalized }
    }
}
