package app.picgather.provider.gdrive

/** 중계 업로드 결과. 실패는 원인별로 구분하고 성공으로 바꾸지 않는다. */
sealed interface RelayUploadResult {
    data class Uploaded(val fileId: String) : RelayUploadResult

    /** 중계 폴더에 같은 sha256 파일이 이미 있어 올리지 않았다. */
    data class AlreadyUploaded(val fileId: String) : RelayUploadResult

    data class Failed(val failure: UploadFailure) : RelayUploadResult
}

sealed interface UploadFailure {
    data object Unauthorized : UploadFailure

    data object StorageQuotaExceeded : UploadFailure

    data class RetriesExhausted(val code: Int) : UploadFailure

    data class Network(val cause: java.io.IOException) : UploadFailure

    data class SourceUnreadable(val cause: java.io.IOException) : UploadFailure

    /** 재시도하지 않는 HTTP 오류. [reason]은 Drive 오류 응답의 `errors[0].reason`. */
    data class Http(val code: Int, val reason: String?) : UploadFailure

    /** Drive 응답 형식이 예상과 다르다 (필드 누락 등). */
    data class UnexpectedResponse(val detail: String) : UploadFailure
}
