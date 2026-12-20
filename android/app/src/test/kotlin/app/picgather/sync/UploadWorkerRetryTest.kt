package app.picgather.sync

import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import app.picgather.provider.gdrive.RelayUploadResult
import app.picgather.provider.gdrive.UploadFailure
import app.picgather.upload.FakeUpload
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** AC-4: 일시 실패는 재시도, 10번째 실행에서도 일시 실패면 영구 실패. 영구 실패는 사유와 함께 기록하고 성공으로 남기지 않는다. */
@RunWith(RobolectricTestRunner::class)
class UploadWorkerRetryTest {
    private val context = RuntimeEnvironment.getApplication()
    private val source = FakeNewPhotoSource().apply { photos[42L] = newPhoto(42, name = "IMG_42.jpg") }
    private val upload = FakeUpload()
    private val history = UploadHistory(context)
    private val graph = testGraph(source = source, history = history, upload = upload)

    private fun run(attempt: Int) = TestListenableWorkerBuilder<UploadWorker>(context)
        .setWorkerFactory(SyncWorkerFactory { graph })
        .setInputData(workDataOf(UploadWorker.KEY_MEDIA_ID to 42L))
        .setRunAttemptCount(attempt)
        .build()
        .doWork()

    @Test
    fun transientFailureRetriesWithoutRecordingFailure() {
        upload.result = RelayUploadResult.Failed(UploadFailure.Network(IOException("offline")))

        assertEquals(ListenableWorker.Result.retry(), run(attempt = 0))
        assertEquals(ListenableWorker.Result.retry(), run(attempt = 8))
        assertTrue(history.failures().isEmpty())
        assertTrue(history.successes().isEmpty())
    }

    @Test
    fun tenthRunStopsRetrying() {
        upload.result = RelayUploadResult.Failed(UploadFailure.RetriesExhausted(503))

        assertEquals(ListenableWorker.Result.failure(), run(attempt = 9))
        val failure = history.failures().single()
        assertEquals(FailureReason.RETRIES_EXHAUSTED, failure.reason)
        assertEquals("IMG_42.jpg", failure.displayName)
        assertEquals(NOW, failure.atMillis)
    }

    @Test
    fun permanentFailureIsRecordedWithReason() {
        upload.result = RelayUploadResult.Failed(UploadFailure.StorageQuotaExceeded)

        assertEquals(ListenableWorker.Result.failure(), run(attempt = 0))
        assertEquals(
            listOf(FailureRecord(42L, "IMG_42.jpg", FailureReason.STORAGE_QUOTA_EXCEEDED, null, NOW)),
            history.failures()
        )
        assertTrue(history.successes().isEmpty())
    }

    @Test
    fun deletedPhotoIsRecordedWithoutName() {
        source.photos.clear()

        assertEquals(ListenableWorker.Result.failure(), run(attempt = 0))
        assertEquals(FailureReason.SOURCE_UNREADABLE, history.failures().single().reason)
    }
}
