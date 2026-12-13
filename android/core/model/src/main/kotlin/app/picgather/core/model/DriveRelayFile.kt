package app.picgather.core.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

private const val RELAY_SCHEMA_VERSION = "1"
private const val MAX_PROPERTY_BYTES = 124
private const val MAX_CAPTURED_AT_LENGTH = 64
private val BYTE_SIZE = Regex("^[1-9][0-9]{0,18}$")

private object Keys {
    const val SCHEMA_VERSION = "schemaVersion"
    const val SHA256 = "sha256"
    const val SOURCE_DEVICE_ID = "sourceDeviceId"
    const val MEDIA_TYPE = "mediaType"
    const val MIME_TYPE = "mimeType"
    const val BYTE_SIZE = "byteSize"
    const val CAPTURED_AT = "capturedAt"
    val ALL = setOf(SCHEMA_VERSION, SHA256, SOURCE_DEVICE_ID, MEDIA_TYPE, MIME_TYPE, BYTE_SIZE, CAPTURED_AT)
}

/**
 * contracts/schemas/drive-relay-file.schema.json (appProperties.schemaVersion "1") 의 Kotlin 표현.
 * Google Drive 중계 폴더에 올리는 파일의 폴더·이름·appProperties 규칙. 위치 정보는 담지 않는다.
 * 스키마 제약과 스키마로 표현하지 못한 일치 규칙(name ↔ sha256·mimeType)을 init에서 검사한다.
 */
@Serializable
data class DriveRelayFile(
    val folderName: String,
    val name: String,
    val mimeType: MimeType,
    val appProperties: Map<String, String>
) {
    init {
        require(folderName == FOLDER_NAME) { "invalid folderName: $folderName" }
        require(appProperties.keys == Keys.ALL) { "appProperties keys must be exactly ${Keys.ALL}" }
        require(appProperties[Keys.SCHEMA_VERSION] == RELAY_SCHEMA_VERSION) { "unsupported relay schemaVersion" }
        appProperties.forEach { (key, value) ->
            require((key + value).toByteArray(Charsets.UTF_8).size <= MAX_PROPERTY_BYTES) {
                "appProperty too long: $key"
            }
        }
        val asset = toAsset()
        require(mimeType == asset.mimeType) { "mimeType does not match appProperties" }
        require(name == fileName(asset)) { "name must be <sha256>.<extension>: $name" }
    }

    /** appProperties를 Asset 계약 모델로 바꾼다. 형식이 틀리면 [IllegalArgumentException]. */
    fun toAsset(): Asset {
        fun value(key: String): String = requireNotNull(appProperties[key]) { "missing appProperty: $key" }
        val byteSize = value(Keys.BYTE_SIZE)
        require(BYTE_SIZE.matches(byteSize)) { "invalid byteSize: $byteSize" }
        val capturedAt = value(Keys.CAPTURED_AT)
        require(capturedAt.length <= MAX_CAPTURED_AT_LENGTH) { "capturedAt too long" }
        return Asset(
            schemaVersion = Asset.SCHEMA_VERSION,
            sha256 = value(Keys.SHA256),
            sourceDeviceId = value(Keys.SOURCE_DEVICE_ID),
            mediaType = ContractJson.decodeFromJsonElement(
                MediaType.serializer(),
                JsonPrimitive(value(Keys.MEDIA_TYPE))
            ),
            mimeType = ContractJson.decodeFromJsonElement(MimeType.serializer(), JsonPrimitive(value(Keys.MIME_TYPE))),
            byteSize = byteSize.toLong(),
            capturedAt = capturedAt
        )
    }

    companion object {
        /** Drive 중계 폴더 이름 (계약 `folderName`). */
        const val FOLDER_NAME = "PicGather"

        /** Asset을 계약 규칙의 중계 파일(이름·폴더·appProperties)로 바꾼다. */
        fun from(asset: Asset): DriveRelayFile = DriveRelayFile(
            folderName = FOLDER_NAME,
            name = fileName(asset),
            mimeType = asset.mimeType,
            appProperties = linkedMapOf(
                Keys.SCHEMA_VERSION to RELAY_SCHEMA_VERSION,
                Keys.SHA256 to asset.sha256,
                Keys.SOURCE_DEVICE_ID to asset.sourceDeviceId,
                Keys.MEDIA_TYPE to serialName(MediaType.serializer(), asset.mediaType),
                Keys.MIME_TYPE to asset.mimeType.value,
                Keys.BYTE_SIZE to asset.byteSize.toString(),
                Keys.CAPTURED_AT to asset.capturedAt
            )
        )

        private fun fileName(asset: Asset): String = "${asset.sha256}.${asset.mimeType.fileExtension}"
    }
}

/** 계약 문자열 값 (예: "image/jpeg"). Drive 요청의 mimeType·검색에 쓴다. */
val MimeType.value: String
    get() = serialName(MimeType.serializer(), this)

/** drive-relay-file 계약의 확장자 규칙. */
val MimeType.fileExtension: String
    get() = when (this) {
        MimeType.IMAGE_JPEG -> "jpg"
        MimeType.IMAGE_HEIC -> "heic"
        MimeType.IMAGE_PNG -> "png"
        MimeType.IMAGE_WEBP -> "webp"
        MimeType.VIDEO_MP4 -> "mp4"
        MimeType.VIDEO_QUICKTIME -> "mov"
    }

private fun <T> serialName(serializer: KSerializer<T>, value: T): String =
    (ContractJson.encodeToJsonElement(serializer, value) as JsonPrimitive).content
