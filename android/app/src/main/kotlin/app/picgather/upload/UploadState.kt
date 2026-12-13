package app.picgather.upload

import app.picgather.provider.gdrive.RelayUploadResult
import app.picgather.provider.gdrive.UploadFailure

/** 업로드 진행·결과. 실패는 원인별로 구분하고 성공으로 바꾸지 않는다. */
sealed interface UploadState {
    data object Idle : UploadState

    /** 원본을 읽어 해시·촬영 시각을 계산하는 중. */
    data object Preparing : UploadState

    data class Uploading(val sentBytes: Long, val totalBytes: Long) : UploadState

    data class Done(val alreadyUploaded: Boolean) : UploadState

    data class Failed(val error: UploadError) : UploadState
}

/** 화면에 보일 업로드 실패 원인. */
sealed interface UploadError {
    data object LocationPermissionMissing : UploadError

    data object NotSignedIn : UploadError

    data class UnsupportedFormat(val mimeType: String?) : UploadError

    data object NoCaptureTime : UploadError

    data object ReadFailed : UploadError

    data object Network : UploadError

    data object StorageQuotaExceeded : UploadError

    data object Unauthorized : UploadError

    data class TemporarilyUnavailable(val httpCode: Int) : UploadError

    data class DriveError(val httpCode: Int?, val detail: String?) : UploadError
}

/** Drive 업로드 결과 → 화면 상태. 실패 원인을 그대로 옮긴다. */
internal fun RelayUploadResult.toUploadState(): UploadState = when (this) {
    is RelayUploadResult.Uploaded -> UploadState.Done(alreadyUploaded = false)
    is RelayUploadResult.AlreadyUploaded -> UploadState.Done(alreadyUploaded = true)
    is RelayUploadResult.Failed -> UploadState.Failed(failure.toUploadError())
}

private fun UploadFailure.toUploadError(): UploadError = when (this) {
    is UploadFailure.Network -> UploadError.Network
    UploadFailure.StorageQuotaExceeded -> UploadError.StorageQuotaExceeded
    UploadFailure.Unauthorized -> UploadError.Unauthorized
    is UploadFailure.RetriesExhausted -> UploadError.TemporarilyUnavailable(code)
    is UploadFailure.Http -> UploadError.DriveError(code, reason)
    is UploadFailure.UnexpectedResponse -> UploadError.DriveError(null, detail)
    is UploadFailure.SourceUnreadable -> UploadError.ReadFailed
}
