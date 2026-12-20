package app.picgather.sync

import app.picgather.photos.PhotoItem

/**
 * [baseline] 이후에 추가된 사진 조회 결과 (AC-2). [next]는 다음 조회의 기준점.
 * [baselineReset]: MediaStore 버전이 바뀌어(재색인) 기준점을 현재 값으로 다시 잡았고, 그 사이 항목은 건너뛰었다.
 */
data class NewPhotoScan(val photos: List<PhotoItem>, val next: MediaBaseline, val baselineReset: Boolean = false)

/** MediaStore 새 사진 조회 경계 (운영: [MediaStoreNewPhotos]). 작업 스레드에서 호출한다. */
interface NewPhotoSource {
    /** 지금 시점의 기준점. 이후에 추가된 사진만 새 사진이다. */
    fun currentBaseline(): MediaBaseline

    /** [baseline] 뒤에 추가된 사진 (기록 중인 `IS_PENDING` 항목 제외). */
    fun addedSince(baseline: MediaBaseline): NewPhotoScan

    /** 업로드 직전 다시 조회한 사진. 지워졌거나 기록 중이면 null. */
    fun find(mediaId: Long): PhotoItem?
}
