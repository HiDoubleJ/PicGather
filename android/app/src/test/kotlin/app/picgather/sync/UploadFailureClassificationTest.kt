package app.picgather.sync

import app.picgather.core.media.AssetReadResult
import app.picgather.provider.gdrive.RelayUploadResult
import app.picgather.provider.gdrive.UploadFailure
import app.picgather.upload.FakePhotoLibrary
import app.picgather.upload.FakeReader
import app.picgather.upload.FakeUpload
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** AC-4: 업로드 실패를 일시 / 영구 / 인가로 나눈다. */
@RunWith(RobolectricTestRunner::class)
class UploadFailureClassificationTest {
    private val photo = newPhoto(42)
    private val source = FakeNewPhotoSource().apply { photos[42L] = photo }
    private val reader = FakeReader()
    private val upload = FakeUpload()
    private val task = AutoUploadTask(source::find, FakePhotoLibrary()::content, reader::read, upload)

    private fun failingWith(failure: UploadFailure): UploadOutcome {
        upload.result = RelayUploadResult.Failed(failure)
        return task.run(42L)
    }

    @Test
    fun transientFailures() {
        listOf(
            UploadFailure.Network(IOException("offline")),
            UploadFailure.RetriesExhausted(503),
            UploadFailure.RetriesExhausted(429),
            UploadFailure.Http(403, "rateLimitExceeded"),
            UploadFailure.Http(403, "userRateLimitExceeded")
        ).forEach { assertTrue("$it", failingWith(it) is UploadOutcome.Transient) }
    }

    @Test
    fun permanentDriveFailures() {
        assertEquals(FailureReason.STORAGE_QUOTA_EXCEEDED, reason(failingWith(UploadFailure.StorageQuotaExceeded)))
        assertEquals(
            FailureReason.SOURCE_UNREADABLE,
            reason(failingWith(UploadFailure.SourceUnreadable(IOException("gone"))))
        )
        assertEquals(FailureReason.DRIVE_ERROR, reason(failingWith(UploadFailure.Http(400, "badRequest"))))
        assertEquals(FailureReason.DRIVE_ERROR, reason(failingWith(UploadFailure.Http(404, null))))
        assertEquals(FailureReason.UNEXPECTED_RESPONSE, reason(failingWith(UploadFailure.UnexpectedResponse("no id"))))
    }

    @Test
    fun unauthorizedNeedsSignIn() {
        assertEquals(UploadOutcome.AuthRequired(photo), failingWith(UploadFailure.Unauthorized))
    }

    @Test
    fun permanentSourceFailures() {
        source.photos[43L] = newPhoto(43, "image/gif")
        assertEquals(FailureReason.UNSUPPORTED_FORMAT, reason(task.run(43L)))
        assertEquals(FailureReason.SOURCE_UNREADABLE, reason(task.run(99L)))
        reader.result = AssetReadResult.NoCaptureTime
        assertEquals(FailureReason.NO_CAPTURE_TIME, reason(task.run(42L)))
        reader.result = AssetReadResult.ReadFailed(SecurityException("ACCESS_MEDIA_LOCATION"))
        assertEquals(FailureReason.SOURCE_UNREADABLE, reason(task.run(42L)))
        assertTrue(upload.uploaded.isEmpty())
    }

    private fun reason(outcome: UploadOutcome): FailureReason? = (outcome as? UploadOutcome.Permanent)?.reason
}
