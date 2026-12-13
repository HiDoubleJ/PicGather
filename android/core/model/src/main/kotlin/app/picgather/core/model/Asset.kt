package app.picgather.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private val SHA256 = Regex("^[a-f0-9]{64}$")

// SHARED-CANDIDATE: 계약 패턴(기기 ID). 사유: device 스키마 deviceId와 같지만 Device는 검사하지 않고 이번 범위에서 바꾸지 않는다 (OOS-2).
private val DEVICE_ID = Regex("^[A-Za-z0-9_-]{8,64}$")

/** contracts/schemas/asset.schema.json (schemaVersion 2) 의 Kotlin 표현. 스키마 제약은 init에서 검사한다. */
@Serializable
data class Asset(
    val schemaVersion: Int,
    val sha256: String,
    val sourceDeviceId: String,
    val mediaType: MediaType,
    val mimeType: MimeType,
    val byteSize: Long,
    val capturedAt: String
) {
    init {
        require(schemaVersion == SCHEMA_VERSION) { "unsupported schemaVersion: $schemaVersion" }
        require(SHA256.matches(sha256)) { "invalid sha256" }
        require(DEVICE_ID.matches(sourceDeviceId)) { "invalid sourceDeviceId" }
        require(byteSize >= 1) { "invalid byteSize: $byteSize" }
        require(Rfc3339.isDateTime(capturedAt)) { "invalid capturedAt: $capturedAt" }
    }

    companion object {
        /** v1은 받지 않는다 (운영 데이터 없음). */
        const val SCHEMA_VERSION = 2
    }
}

@Serializable
enum class MediaType {
    @SerialName("image")
    IMAGE,

    @SerialName("video")
    VIDEO
}

@Serializable
enum class MimeType {
    @SerialName("image/jpeg")
    IMAGE_JPEG,

    @SerialName("image/heic")
    IMAGE_HEIC,

    @SerialName("image/png")
    IMAGE_PNG,

    @SerialName("image/webp")
    IMAGE_WEBP,

    @SerialName("video/mp4")
    VIDEO_MP4,

    @SerialName("video/quicktime")
    VIDEO_QUICKTIME
}
