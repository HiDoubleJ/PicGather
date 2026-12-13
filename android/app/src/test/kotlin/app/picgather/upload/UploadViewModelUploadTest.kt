package app.picgather.upload

import app.picgather.auth.SignInResult
import app.picgather.core.media.AssetReadResult
import app.picgather.core.model.MimeType
import app.picgather.photos.PhotoAccess
import app.picgather.provider.gdrive.RelayUploadResult
import app.picgather.provider.gdrive.SourceReadException
import app.picgather.provider.gdrive.UploadFailure
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** AC-10 (+AC-7 표시): 사진 1장 선택 → 형식 확인 → 원본 읽기 → 업로드 진행·결과·원인 표시. */
@RunWith(RobolectricTestRunner::class)
class UploadViewModelUploadTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val library = FakePhotoLibrary(listOf(photo(1), photo(2, mime = "image/gif")))
    private val reader = FakeReader()
    private val upload = FakeUpload()

    private fun readyViewModel(): UploadViewModel =
        UploadViewModel(FakeDriveAuth(), library, reader::read, upload, main.dispatcher).apply {
            onSignInResult(SignInResult.Success("user@example.com"))
            onPhotoAccess(PhotoAccess.Granted(partial = false, location = true))
        }

    @Test
    fun uploadShowsProgressThenSuccess() {
        val vm = readyViewModel()
        val seen = mutableListOf<UploadState>()
        upload.afterEachProgress = { seen += vm.state.value.upload }
        val beforeRead = reader.reads.size
        reader.onRead = { seen += vm.state.value.upload }

        vm.upload(library.photos.first())

        assertEquals(0, beforeRead)
        assertEquals(listOf(MimeType.IMAGE_JPEG), reader.reads)
        assertEquals(listOf(testAsset), upload.uploaded)
        assertTrue(seen.toString(), seen.contains(UploadState.Preparing))
        assertTrue(seen.toString(), seen.contains(UploadState.Uploading(1, 3)))
        assertTrue(seen.toString(), seen.contains(UploadState.Uploading(3, 3)))
        assertEquals(UploadState.Done(alreadyUploaded = false), vm.state.value.upload)
    }

    @Test
    fun alreadyUploadedIsDistinct() {
        upload.result = RelayUploadResult.AlreadyUploaded("file7")
        val vm = readyViewModel()

        vm.upload(library.photos.first())

        assertEquals(UploadState.Done(alreadyUploaded = true), vm.state.value.upload)
    }

    @Test
    fun unsupportedFormatIsNotUploaded() {
        val vm = readyViewModel()

        vm.upload(library.photos[1])

        assertEquals(UploadState.Failed(UploadError.UnsupportedFormat("image/gif")), vm.state.value.upload)
        assertTrue(reader.reads.isEmpty())
        assertTrue(upload.uploaded.isEmpty())
    }

    @Test
    fun readProblemsShowCause() {
        val cases = mapOf(
            AssetReadResult.NoCaptureTime to UploadError.NoCaptureTime,
            AssetReadResult.ReadFailed(IOException("gone")) to UploadError.ReadFailed
        )
        cases.forEach { (readResult, error) ->
            reader.result = readResult
            val vm = readyViewModel()
            vm.upload(library.photos.first())
            assertEquals(UploadState.Failed(error), vm.state.value.upload)
        }
        assertTrue(upload.uploaded.isEmpty())
    }

    @Test
    fun uploadFailuresKeepTheirCause() {
        val cases = mapOf(
            UploadFailure.Network(IOException("offline")) to UploadError.Network,
            UploadFailure.StorageQuotaExceeded to UploadError.StorageQuotaExceeded,
            UploadFailure.Unauthorized to UploadError.Unauthorized,
            UploadFailure.RetriesExhausted(503) to UploadError.TemporarilyUnavailable(503),
            UploadFailure.Http(400, "badRequest") to UploadError.DriveError(400, "badRequest"),
            UploadFailure.UnexpectedResponse("missing id") to UploadError.DriveError(null, "missing id"),
            UploadFailure.SourceUnreadable(SourceReadException(IOException("revoked"))) to UploadError.ReadFailed
        )
        cases.forEach { (failure, error) ->
            upload.result = RelayUploadResult.Failed(failure)
            val vm = readyViewModel()
            vm.upload(library.photos.first())
            assertEquals(failure.toString(), UploadState.Failed(error), vm.state.value.upload)
        }
    }

    @Test
    fun uploadRequiresSignIn() {
        val vm = UploadViewModel(FakeDriveAuth(), library, reader::read, upload, main.dispatcher)
        vm.onPhotoAccess(PhotoAccess.Granted(partial = false, location = true))

        vm.upload(library.photos.first())

        assertEquals(UploadState.Failed(UploadError.NotSignedIn), vm.state.value.upload)
        assertTrue(upload.uploaded.isEmpty())
    }

    @Test
    fun photoListFailureIsShown() {
        val failing = object : app.picgather.photos.PhotoLibrary by library {
            override suspend fun list(): List<app.picgather.photos.PhotoItem> = throw SecurityException("revoked")
        }
        val vm = UploadViewModel(FakeDriveAuth(), failing, reader::read, upload, main.dispatcher)

        vm.onPhotoAccess(PhotoAccess.Granted(partial = false, location = true))

        assertTrue(vm.state.value.photosLoadFailed)
        assertTrue(vm.state.value.photos.isEmpty())
    }
}
