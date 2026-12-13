package app.picgather.core.media

import app.picgather.core.model.Asset
import app.picgather.core.model.MediaType
import app.picgather.core.model.MimeType
import java.security.MessageDigest
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AssetReaderTest {
    private val reader = AssetReader(deviceId = { "dev_android_test01" }, zone = { ZoneId.of("Asia/Seoul") })

    private fun readAsset(content: PhotoContent, mime: MimeType): Asset =
        (reader.read(content, mime) as AssetReadResult.Success).asset

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    @Test
    fun jpegWithExifBecomesV2Asset() {
        val bytes = SyntheticJpeg.withExif("2026:11:18 23:41:07", "-05:00")

        val result = reader.read(FakePhotoContent(bytes, dateTakenMillis = 1L), MimeType.IMAGE_JPEG)

        val asset = (result as AssetReadResult.Success).asset
        assertEquals(Asset.SCHEMA_VERSION, asset.schemaVersion)
        assertEquals(2, asset.schemaVersion)
        assertEquals(sha256Hex(bytes), asset.sha256)
        assertEquals(bytes.size.toLong(), asset.byteSize)
        assertEquals("dev_android_test01", asset.sourceDeviceId)
        assertEquals(MediaType.IMAGE, asset.mediaType)
        assertEquals(MimeType.IMAGE_JPEG, asset.mimeType)
        assertEquals("2026-11-18T23:41:07-05:00", asset.capturedAt)
    }

    @Test
    fun knownVectorHashIsLowerCaseHex() {
        val bytes = "abc".toByteArray()

        val asset = (
            reader.read(
                FakePhotoContent(bytes, dateTakenMillis = 1_000L),
                MimeType.IMAGE_PNG
            ) as AssetReadResult.Success
            ).asset

        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", asset.sha256)
        assertEquals("1970-01-01T09:00:01+09:00", asset.capturedAt)
    }

    @Test
    fun largeContentIsHashedCompletely() {
        val bytes = ByteArray(5 * 1024 * 1024 + 123) { (it % 251).toByte() }

        val asset = (
            reader.read(
                FakePhotoContent(bytes, dateTakenMillis = 1_000L),
                MimeType.IMAGE_WEBP
            ) as AssetReadResult.Success
            ).asset

        assertEquals(sha256Hex(bytes), asset.sha256)
        assertEquals(bytes.size.toLong(), asset.byteSize)
    }

    @Test
    fun exifWithoutOffsetUsesDeviceZone() {
        val bytes = SyntheticJpeg.withExif("2026:11:18 23:41:07")

        val asset = (reader.read(FakePhotoContent(bytes), MimeType.IMAGE_JPEG) as AssetReadResult.Success).asset

        assertEquals("2026-11-18T23:41:07+09:00", asset.capturedAt)
    }

    @Test
    fun noCaptureTimeIsRejected() {
        val bytes = SyntheticJpeg.withExif(dateTimeOriginal = null)

        assertEquals(AssetReadResult.NoCaptureTime, reader.read(FakePhotoContent(bytes), MimeType.IMAGE_JPEG))
    }

    @Test
    fun readFailureIsReportedNotHidden() {
        val result = reader.read(FakePhotoContent(ByteArray(1), failOpen = true), MimeType.IMAGE_JPEG)

        assertTrue(result is AssetReadResult.ReadFailed)
    }
}
