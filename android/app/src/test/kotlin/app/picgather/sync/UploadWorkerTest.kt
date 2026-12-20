package app.picgather.sync

import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import app.picgather.core.model.MimeType
import app.picgather.provider.gdrive.RelayUploadResult
import app.picgather.upload.FakePhotoLibrary
import app.picgather.upload.FakeReader
import app.picgather.upload.FakeUpload
import app.picgather.upload.testAsset
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** AC-3: 업로드 작업은 M1 원본 읽기·Drive 업로더를 그대로 쓰고, 성공(업로드됨/이미 올림)을 최근 기록에 남긴다. */
@RunWith(RobolectricTestRunner::class)
class UploadWorkerTest {
    private val context = RuntimeEnvironment.getApplication()
    private val source = FakeNewPhotoSource()
    private val library = FakePhotoLibrary()
    private val reader = FakeReader()
    private val upload = FakeUpload()
    private val history = UploadHistory(context)
    private val graph =
        testGraph(source = source, history = history, library = library, reader = reader, upload = upload)

    private fun worker(mediaId: Long, attempt: Int = 0) = TestListenableWorkerBuilder<UploadWorker>(context)
        .setWorkerFactory(SyncWorkerFactory { graph })
        .setInputData(workDataOf(UploadWorker.KEY_MEDIA_ID to mediaId))
        .setRunAttemptCount(attempt)
        .build()

    @Test
    fun uploadsOriginalThroughM1PathAndRecordsSuccess() {
        source.photos[42L] = newPhoto(42, "image/heic", name = "IMG_42.heic")

        val result = worker(42L).doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(listOf(42L), library.opened.map { it.id })
        assertEquals(listOf(MimeType.IMAGE_HEIC), reader.reads)
        assertEquals(listOf(testAsset), upload.uploaded)
        assertEquals(
            listOf(SuccessRecord(42L, "IMG_42.heic", alreadyUploaded = false, atMillis = NOW)),
            UploadHistory(context).successes()
        )
    }

    @Test
    fun alreadyUploadedIsASuccessToo() {
        source.photos[43L] = newPhoto(43)
        upload.result = RelayUploadResult.AlreadyUploaded("file9")

        val result = worker(43L).doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(true, history.successes().single().alreadyUploaded)
    }
}
