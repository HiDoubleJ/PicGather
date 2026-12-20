package app.picgather.sync

import app.picgather.core.media.AssetReadResult
import app.picgather.core.media.PhotoContent
import app.picgather.core.model.MimeType
import app.picgather.photos.PhotoFormats
import app.picgather.photos.PhotoItem
import app.picgather.provider.gdrive.RelayUploadResult
import app.picgather.provider.gdrive.UploadFailure
import app.picgather.upload.RelayUpload

/** 사진 1장 업로드 결과 (AC-3, AC-4). */
sealed interface UploadOutcome {
    val photo: PhotoItem?

    data class Done(override val photo: PhotoItem, val alreadyUploaded: Boolean) : UploadOutcome

    /** 다시 시도하면 될 수 있는 실패 (네트워크, 429·5xx 소진, rate limit). */
    data class Transient(override val photo: PhotoItem, val detail: String) : UploadOutcome

    data class Permanent(override val photo: PhotoItem?, val reason: FailureReason, val detail: String?) :
        UploadOutcome

    /** Drive 토큰을 받을 수 없다 (동의가 다시 필요하거나 401). */
    data class AuthRequired(override val photo: PhotoItem) : UploadOutcome
}

/**
 * MediaStore 사진 1장을 M1 경로 그대로 올린다 (AC-3): 원본(위치 EXIF 포함) 읽기 → [readAsset](해시·촬영 시각, 위치 제외)
 * → [relayUpload](`DriveRelayUploader`: 중복 확인, 재개 가능 업로드). 블로킹이라 워커 스레드에서 부른다.
 */
class AutoUploadTask(
    private val find: (Long) -> PhotoItem?,
    private val content: (PhotoItem) -> PhotoContent,
    private val readAsset: (PhotoContent, MimeType) -> AssetReadResult,
    private val relayUpload: RelayUpload
) {
    /** 업로드하지 않고 사진 정보만 본다 (멈춘 사진 기록용). */
    fun photo(mediaId: Long): PhotoItem? = find(mediaId)

    fun run(mediaId: Long): UploadOutcome = find(mediaId)?.let(::upload)
        ?: UploadOutcome.Permanent(null, FailureReason.SOURCE_UNREADABLE, "photo $mediaId no longer exists")

    private fun upload(photo: PhotoItem): UploadOutcome {
        val mimeType = PhotoFormats.contractMimeType(photo.mimeType)
            ?: return UploadOutcome.Permanent(photo, FailureReason.UNSUPPORTED_FORMAT, photo.mimeType)
        val source = content(photo)
        return when (val read = readAsset(source, mimeType)) {
            AssetReadResult.NoCaptureTime -> UploadOutcome.Permanent(photo, FailureReason.NO_CAPTURE_TIME, null)

            is AssetReadResult.ReadFailed ->
                UploadOutcome.Permanent(photo, FailureReason.SOURCE_UNREADABLE, read.cause.message)

            is AssetReadResult.Success -> when (
                val result = relayUpload.upload(read.asset, { _, _ ->
                }, source::open)
            ) {
                is RelayUploadResult.Uploaded -> UploadOutcome.Done(photo, alreadyUploaded = false)
                is RelayUploadResult.AlreadyUploaded -> UploadOutcome.Done(photo, alreadyUploaded = true)
                is RelayUploadResult.Failed -> classify(photo, result.failure)
            }
        }
    }

    /** AC-4 실패 분류. M1 업로더 내부의 짧은 재시도(3회)를 거친 뒤의 결과다. */
    private fun classify(photo: PhotoItem, failure: UploadFailure): UploadOutcome = when (failure) {
        is UploadFailure.Network -> UploadOutcome.Transient(photo, "network: ${failure.cause.message}")

        is UploadFailure.RetriesExhausted -> UploadOutcome.Transient(photo, "HTTP ${failure.code}")

        is UploadFailure.Http -> if (failure.code == HTTP_FORBIDDEN && failure.reason in RATE_LIMIT_REASONS) {
            UploadOutcome.Transient(photo, "HTTP ${failure.code} ${failure.reason}")
        } else {
            UploadOutcome.Permanent(
                photo,
                FailureReason.DRIVE_ERROR,
                "HTTP ${failure.code} ${failure.reason.orEmpty()}"
            )
        }

        UploadFailure.StorageQuotaExceeded -> UploadOutcome.Permanent(photo, FailureReason.STORAGE_QUOTA_EXCEEDED, null)

        is UploadFailure.SourceUnreadable ->
            UploadOutcome.Permanent(photo, FailureReason.SOURCE_UNREADABLE, failure.cause.message)

        is UploadFailure.UnexpectedResponse ->
            UploadOutcome.Permanent(photo, FailureReason.UNEXPECTED_RESPONSE, failure.detail)

        UploadFailure.Unauthorized -> UploadOutcome.AuthRequired(photo)
    }

    private companion object {
        const val HTTP_FORBIDDEN = 403

        // SHARED-CANDIDATE: 인프라(에러 코드). 사유: provider/gdrive DriveCaller의 RATE_LIMIT_REASONS(internal)와 같은 값.
        val RATE_LIMIT_REASONS = setOf("rateLimitExceeded", "userRateLimitExceeded")
    }
}
