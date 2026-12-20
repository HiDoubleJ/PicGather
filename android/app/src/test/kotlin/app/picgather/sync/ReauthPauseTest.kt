package app.picgather.sync

import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import app.picgather.provider.gdrive.RelayUploadResult
import app.picgather.provider.gdrive.UploadFailure
import app.picgather.upload.FakeUpload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** AC-5: Drive 토큰을 받을 수 없으면 "권한 필요"로 멈추고 알리며, 다시 로그인하면 멈춘 사진을 다시 예약한다. */
@RunWith(RobolectricTestRunner::class)
class ReauthPauseTest {
    private val context = RuntimeEnvironment.getApplication()
    private val settings = InMemorySettings(enabled = true, baseline = MediaBaseline.Generation("v1", 1L, 1L))
    private val source = FakeNewPhotoSource().apply {
        photos[42L] = newPhoto(42, name = "IMG_42.jpg")
        photos[43L] = newPhoto(43, name = "IMG_43.jpg")
    }
    private val upload = FakeUpload()
    private val history = UploadHistory(context)
    private val notifier = FakeNotifier()
    private val scheduler = FakeScheduler()
    private val graph = testGraph(
        settings = settings,
        source = source,
        scheduler = scheduler,
        history = history,
        upload = upload,
        notifier = notifier
    )

    private fun run(mediaId: Long) = TestListenableWorkerBuilder<UploadWorker>(context)
        .setWorkerFactory(SyncWorkerFactory { graph })
        .setInputData(workDataOf(UploadWorker.KEY_MEDIA_ID to mediaId))
        .build()
        .doWork()

    @Test
    fun unauthorizedParksPhotoMarksReauthAndNotifies() {
        upload.result = RelayUploadResult.Failed(UploadFailure.Unauthorized)

        assertEquals(ListenableWorker.Result.failure(workDataOf(UploadWorker.KEY_PAUSED to true)), run(42L))

        assertTrue(settings.reauthRequired)
        assertEquals(listOf(ParkedPhoto(42L, "IMG_42.jpg")), history.parked())
        assertEquals(1, notifier.notified)
        assertTrue(history.failures().isEmpty())
        assertTrue(history.successes().isEmpty())
    }

    @Test
    fun remainingUploadsDoNotRunWhileReauthRequired() {
        settings.reauthRequired = true

        assertEquals(ListenableWorker.Result.failure(workDataOf(UploadWorker.KEY_PAUSED to true)), run(43L))

        assertTrue(upload.uploaded.isEmpty())
        assertEquals(listOf(ParkedPhoto(43L, "IMG_43.jpg")), history.parked())
        assertEquals(0, notifier.notified)
    }

    @Test
    fun signingInAgainResumesParkedPhotos() {
        settings.reauthRequired = true
        history.park(ParkedPhoto(42L, "IMG_42.jpg"))
        history.park(ParkedPhoto(43L, "IMG_43.jpg"))
        val controller = AutoUploadController(settings, source, scheduler, history)

        controller.onDriveAuthorized()

        assertFalse(settings.reauthRequired)
        assertEquals(listOf(42L, 43L), scheduler.enqueued)
        assertTrue(history.parked().isEmpty())
    }

    @Test
    fun signingInWithoutPauseChangesNothing() {
        AutoUploadController(settings, source, scheduler, history).onDriveAuthorized()

        assertTrue(scheduler.enqueued.isEmpty())
    }
}
