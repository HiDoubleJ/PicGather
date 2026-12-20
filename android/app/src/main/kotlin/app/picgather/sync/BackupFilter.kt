package app.picgather.sync

import app.picgather.photos.PhotoFormats
import app.picgather.photos.PhotoItem

/**
 * 백업 대상 판정 단계 (AC-2, 가이드 5.1). 앨범 선택 백업(보류, ADR-0008)은 나중에 여기에 붙인다.
 * 지금은 지원 형식(JPEG·HEIC·WebP·PNG = Asset v2 계약의 사진 MIME, M1 `PhotoFormats`)만 본다 (refined-prd OOS-3).
 */
fun interface BackupFilter {
    fun isTarget(photo: PhotoItem): Boolean

    companion object {
        val SupportedFormats = BackupFilter { PhotoFormats.contractMimeType(it.mimeType) != null }
    }
}
