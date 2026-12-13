package app.picgather.core.media

import android.media.ExifInterface
import app.picgather.core.model.Asset
import app.picgather.core.model.MediaType
import app.picgather.core.model.MimeType
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.time.ZoneId

private const val BUFFER_SIZE = 64 * 1024

/** 사진 원본을 읽어 만든 결과. 실패는 원인별로 구분하고 성공으로 바꾸지 않는다. */
sealed interface AssetReadResult {
    data class Success(val asset: Asset) : AssetReadResult

    /** EXIF 촬영 시각도 MediaStore DATE_TAKEN도 없다. */
    data object NoCaptureTime : AssetReadResult

    /** 원본을 읽지 못했다 (권한 철회, 파일 삭제, I/O 오류 등). */
    data class ReadFailed(val cause: Exception) : AssetReadResult
}

/**
 * 사진 원본 바이트로 Asset v2 메타데이터를 만든다 (AC-5).
 * SHA-256은 스트리밍으로 계산해 원본 전체를 메모리에 올리지 않는다. 위치 정보는 읽지 않는다.
 */
class AssetReader(private val deviceId: () -> String, private val zone: () -> ZoneId) {
    fun read(photo: PhotoContent, mimeType: MimeType): AssetReadResult = try {
        toResult(photo, mimeType, Source(photo.open().use(::sha256), photo.open().use(::readCaptureTags)))
    } catch (e: IOException) {
        AssetReadResult.ReadFailed(e)
    } catch (e: SecurityException) {
        AssetReadResult.ReadFailed(e)
    }

    private fun toResult(photo: PhotoContent, mimeType: MimeType, source: Source): AssetReadResult {
        val capturedAt = CapturedAtResolver.resolve(
            source.exifDateTimeOriginal,
            source.exifOffsetTimeOriginal,
            photo.dateTakenMillis,
            zone()
        ) ?: return AssetReadResult.NoCaptureTime
        return AssetReadResult.Success(
            Asset(
                schemaVersion = Asset.SCHEMA_VERSION,
                sha256 = source.digest.hex,
                sourceDeviceId = deviceId(),
                mediaType = MediaType.IMAGE,
                mimeType = mimeType,
                byteSize = source.digest.byteSize,
                capturedAt = capturedAt
            )
        )
    }

    private class Source(val digest: Digest, exif: Pair<String?, String?>) {
        val exifDateTimeOriginal = exif.first
        val exifOffsetTimeOriginal = exif.second
    }

    private class Digest(val hex: String, val byteSize: Long)

    private fun sha256(input: InputStream): Digest {
        val md = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0L
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            md.update(buffer, 0, n)
            total += n
        }
        return Digest(md.digest().joinToString("") { "%02x".format(it) }, total)
    }

    private fun readCaptureTags(input: InputStream): Pair<String?, String?> {
        val exif = ExifInterface(input)
        return exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) to
            exif.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL)
    }
}
