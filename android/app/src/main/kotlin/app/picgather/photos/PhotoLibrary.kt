package app.picgather.photos

import android.net.Uri
import app.picgather.core.media.PhotoContent

/** MediaStore 사진 한 장의 목록 항목. */
data class PhotoItem(
    val id: Long,
    val uri: Uri,
    val displayName: String?,
    val mimeType: String?,
    val dateTakenMillis: Long?
)

/** 사진 목록과 원본 읽기 경계. 테스트에서는 Fake로 바꾼다. */
interface PhotoLibrary {
    /** 최신순 사진 목록 (부분 접근이면 허용한 사진만). */
    suspend fun list(): List<PhotoItem>

    /** 위치 EXIF가 포함된 원본을 읽는 [PhotoContent]. */
    fun content(item: PhotoItem): PhotoContent
}
