package app.picgather.upload

import android.app.PendingIntent
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import app.picgather.auth.DriveAuthorization
import app.picgather.auth.DriveAuthorizationGateway
import app.picgather.core.media.AssetReadResult
import app.picgather.core.media.PhotoContent
import app.picgather.core.model.Asset
import app.picgather.core.model.MediaType
import app.picgather.core.model.MimeType
import app.picgather.photos.PhotoItem
import app.picgather.photos.PhotoLibrary
import app.picgather.provider.gdrive.RelayUploadResult
import java.io.ByteArrayInputStream
import java.io.InputStream
import org.robolectric.RuntimeEnvironment

class FakeDriveAuth(
    var next: DriveAuthorization = DriveAuthorization.Granted,
    var afterConsent: DriveAuthorization = DriveAuthorization.Granted
) : DriveAuthorizationGateway {
    var authorizeCalls = 0
        private set

    override suspend fun authorize(): DriveAuthorization {
        authorizeCalls++
        return next
    }

    override suspend fun resultFromConsent(data: Intent?): DriveAuthorization = afterConsent
}

fun consentIntentSender(): IntentSender = PendingIntent.getActivity(
    RuntimeEnvironment.getApplication(),
    0,
    Intent("consent"),
    PendingIntent.FLAG_IMMUTABLE
).intentSender

class FakePhotoLibrary(var photos: List<PhotoItem> = emptyList()) : PhotoLibrary {
    var opened = mutableListOf<PhotoItem>()

    override suspend fun list(): List<PhotoItem> = photos

    override fun content(item: PhotoItem): PhotoContent {
        opened += item
        return object : PhotoContent {
            override val dateTakenMillis: Long? = item.dateTakenMillis

            override fun open(): InputStream = ByteArrayInputStream(byteArrayOf(1, 2, 3))
        }
    }
}

fun photo(id: Long, mime: String = "image/jpeg") = PhotoItem(
    id = id,
    uri = Uri.parse("content://media/external/images/media/$id"),
    displayName = "IMG_$id",
    mimeType = mime,
    dateTakenMillis = 1_000L * id
)

val testAsset = Asset(
    schemaVersion = Asset.SCHEMA_VERSION,
    sha256 = "0b6f5b9ad7c1a4e1f2d3c4b5a69788796a5b4c3d2e1f00112233445566778899",
    sourceDeviceId = "dev_android_test01",
    mediaType = MediaType.IMAGE,
    mimeType = MimeType.IMAGE_JPEG,
    byteSize = 3,
    capturedAt = "2026-11-18T23:41:07Z"
)

/** 업로드 호출을 기록하고 진행률 [progress]를 흘린 뒤 [result]를 돌려준다. */
class FakeUpload(var result: RelayUploadResult = RelayUploadResult.Uploaded("file1")) : RelayUpload {
    val uploaded = mutableListOf<Asset>()
    var progress: List<Pair<Long, Long>> = listOf(1L to 3L, 3L to 3L)
    var afterEachProgress: () -> Unit = {}

    override fun upload(asset: Asset, onProgress: (Long, Long) -> Unit, content: () -> InputStream): RelayUploadResult {
        uploaded += asset
        content().close()
        progress.forEach { (sent, total) ->
            onProgress(sent, total)
            afterEachProgress()
        }
        return result
    }
}

class FakeReader(var result: AssetReadResult = AssetReadResult.Success(testAsset)) {
    val reads = mutableListOf<MimeType>()
    var onRead: () -> Unit = {}

    fun read(content: PhotoContent, mime: MimeType): AssetReadResult {
        onRead()
        content.open().close()
        reads += mime
        return result
    }
}
