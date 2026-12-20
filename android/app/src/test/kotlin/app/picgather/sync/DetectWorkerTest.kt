package app.picgather.sync

import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** AC-2: 감지 작업은 감지 로직을 실행하고, 트리거 작업은 끝날 때 다시 등록한다 (트리거는 일회성). */
@RunWith(RobolectricTestRunner::class)
class DetectWorkerTest {
    private val context = RuntimeEnvironment.getApplication()
    private val settings = InMemorySettings(enabled = true, baseline = MediaBaseline.Generation("v1", 40L, 0L))
    private val source = FakeNewPhotoSource()
    private val scheduler = FakeScheduler()
    private val graph = testGraph(settings = settings, source = source, scheduler = scheduler)

    private fun worker(fromTrigger: Boolean) = TestListenableWorkerBuilder<DetectWorker>(context)
        .setWorkerFactory(SyncWorkerFactory { graph })
        .setInputData(workDataOf(DetectWorker.KEY_FROM_TRIGGER to fromTrigger))
        .build()

    @Test
    fun triggerWorkDetectsAndRegistersNextTrigger() {
        source.scan = { NewPhotoScan(listOf(newPhoto(41)), MediaBaseline.Generation("v1", 41L, 41L)) }

        val result = worker(fromTrigger = true).doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(listOf(41L), scheduler.enqueued)
        assertEquals(1, scheduler.triggerRescheduled)
    }

    @Test
    fun periodicWorkDetectsAndRestoresMissingTrigger() {
        worker(fromTrigger = false).doWork()

        assertEquals(1, source.scannedFrom.size)
        assertEquals(1, scheduler.detectionScheduled)
        assertEquals(0, scheduler.triggerRescheduled)
    }

    @Test
    fun disabledDoesNotReschedule() {
        settings.enabled = false

        worker(fromTrigger = true).doWork()

        assertTrue(source.scannedFrom.isEmpty())
        assertEquals(0, scheduler.triggerRescheduled)
    }

    @Test
    fun revokedPhotoPermissionFailsButKeepsWatching() {
        source.scan = { throw SecurityException("permission revoked") }

        val result = worker(fromTrigger = true).doWork()

        assertEquals(ListenableWorker.Result.failure(), result)
        assertEquals(1, scheduler.triggerRescheduled)
    }
}
