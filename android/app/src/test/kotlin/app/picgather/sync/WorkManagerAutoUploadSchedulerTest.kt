package app.picgather.sync

import android.provider.MediaStore
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** AC-2: content URI 트리거 감지(일회성) + 6시간 주기 보정, 같은 사진은 큐에 한 번만. 테스트용 WorkManager. */
@RunWith(RobolectricTestRunner::class)
class WorkManagerAutoUploadSchedulerTest {
    private val context = RuntimeEnvironment.getApplication()
    private val settings = InMemorySettings(enabled = true)
    private lateinit var workManager: WorkManager
    private lateinit var scheduler: WorkManagerAutoUploadScheduler

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build()
        )
        workManager = WorkManager.getInstance(context)
        scheduler = WorkManagerAutoUploadScheduler({ workManager }, settings)
    }

    private fun unique(name: String): List<WorkInfo> = workManager.getWorkInfosForUniqueWork(name).get()

    @Test
    fun detectionUsesContentUriTriggerAndPeriodicCatchUp() {
        scheduler.scheduleDetection()

        val trigger = unique(WorkManagerAutoUploadScheduler.DETECT_TRIGGER_WORK).single()
        assertEquals(WorkInfo.State.ENQUEUED, trigger.state)
        assertEquals(
            setOf(Constraints.ContentUriTrigger(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true)),
            trigger.constraints.contentUriTriggers
        )
        val periodic = unique(WorkManagerAutoUploadScheduler.DETECT_PERIODIC_WORK).single()
        assertEquals(TimeUnit.HOURS.toMillis(6), periodic.periodicityInfo?.repeatIntervalMillis)
    }

    @Test
    fun schedulingTwiceKeepsExistingDetectionButRescheduleReplacesTrigger() {
        scheduler.scheduleDetection()
        val first = unique(WorkManagerAutoUploadScheduler.DETECT_TRIGGER_WORK).single().id

        scheduler.scheduleDetection()
        assertEquals(first, unique(WorkManagerAutoUploadScheduler.DETECT_TRIGGER_WORK).single().id)

        scheduler.rescheduleTrigger()
        val replaced = unique(WorkManagerAutoUploadScheduler.DETECT_TRIGGER_WORK)
            .single { it.state == WorkInfo.State.ENQUEUED }
        assertNotEquals(first, replaced.id)
    }

    @Test
    fun samePhotoIsQueuedOnce() {
        scheduler.enqueueUpload(7L)
        scheduler.enqueueUpload(7L)

        val infos = unique(WorkManagerAutoUploadScheduler.uploadWorkName(7L))
        assertEquals(1, infos.size)
        assertTrue(WorkManagerAutoUploadScheduler.TAG_UPLOAD in infos.single().tags)
    }

    @Test
    fun cancelAllCancelsDetectionAndUploads() {
        scheduler.scheduleDetection()
        scheduler.enqueueUpload(7L)

        scheduler.cancelAll()

        listOf(
            WorkManagerAutoUploadScheduler.DETECT_TRIGGER_WORK,
            WorkManagerAutoUploadScheduler.DETECT_PERIODIC_WORK,
            WorkManagerAutoUploadScheduler.uploadWorkName(7L)
        ).forEach { name -> assertTrue(name, unique(name).all { it.state == WorkInfo.State.CANCELLED }) }
    }
}

/** AC-3: 업로드 작업 제약 = Wi-Fi 등 비종량 네트워크 (+ 충전 조건), 충전 조건을 바꾸면 대기 작업에도 반영. */
@RunWith(RobolectricTestRunner::class)
class UploadConstraintsTest {
    private val context = RuntimeEnvironment.getApplication()
    private val settings = InMemorySettings(enabled = true)
    private lateinit var workManager: WorkManager
    private lateinit var scheduler: WorkManagerAutoUploadScheduler

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build()
        )
        workManager = WorkManager.getInstance(context)
        scheduler = WorkManagerAutoUploadScheduler({ workManager }, settings)
    }

    private fun pending(id: Long): WorkInfo = workManager
        .getWorkInfosForUniqueWork(WorkManagerAutoUploadScheduler.uploadWorkName(id)).get()
        .single { it.state == WorkInfo.State.ENQUEUED }

    @Test
    fun uploadRequiresUnmeteredNetwork() {
        scheduler.enqueueUpload(7L)

        val constraints = pending(7L).constraints
        assertEquals(NetworkType.UNMETERED, constraints.requiredNetworkType)
        assertEquals(false, constraints.requiresCharging())
    }

    @Test
    fun chargingConditionAppliesToNewAndPendingUploads() {
        scheduler.enqueueUpload(7L)
        settings.requireCharging = true

        scheduler.reschedulePendingUploads()
        scheduler.enqueueUpload(8L)

        assertTrue(pending(7L).constraints.requiresCharging())
        assertTrue(pending(8L).constraints.requiresCharging())
        assertEquals(NetworkType.UNMETERED, pending(7L).constraints.requiredNetworkType)
    }
}
