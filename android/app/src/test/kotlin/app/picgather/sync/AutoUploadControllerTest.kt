package app.picgather.sync

import android.os.Build
import app.picgather.photos.PhotoAccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** AC-1: 자동 업로드 켜기·끄기, 켠 시점 기준점·충전 조건 저장(앱 재시작 후 유지), 권한 상태별 거부. */
@RunWith(RobolectricTestRunner::class)
class AutoUploadControllerTest {
    private val context = RuntimeEnvironment.getApplication()
    private val scheduler = FakeScheduler()
    private val photos = FakeNewPhotoSource()
    private val controller =
        AutoUploadController(AutoUploadSettings(context), photos, scheduler, UploadHistory(context))

    private fun reloaded() = AutoUploadSettings(context)

    @Test
    fun enablingWithFullAccessStoresBaselineAndSchedulesDetection() {
        val result = controller.enable(PhotoAccess.Granted(partial = false, location = true))

        assertEquals(EnableResult.Enabled, result)
        val stored = reloaded()
        assertTrue(stored.enabled)
        assertEquals(MediaBaseline.Generation("v1", 40L, Long.MAX_VALUE), stored.baseline)
        assertFalse(stored.requireCharging)
        assertEquals(1, scheduler.detectionScheduled)
    }

    @Test
    fun api29BaselineSurvivesRestart() {
        photos.current = MediaBaseline.DateAdded(key = 1_766_000_000L, lastId = 912L)

        controller.enable(PhotoAccess.Granted(partial = false, location = true))

        assertEquals(MediaBaseline.DateAdded(1_766_000_000L, 912L), reloaded().baseline)
    }

    @Test
    fun partialAccessIsRefused() {
        val result = controller.enable(PhotoAccess.Granted(partial = true, location = true))

        assertEquals(EnableResult.FullAccessRequired, result)
        assertNotEnabled()
    }

    @Test
    fun missingLocationPermissionIsRefused() {
        val result = controller.enable(PhotoAccess.Granted(partial = false, location = false))

        assertEquals(EnableResult.LocationRequired, result)
        assertNotEnabled()
    }

    @Test
    fun missingPhotoPermissionAsksForIt() {
        assertEquals(EnableResult.PhotoPermissionRequired(true), controller.enable(PhotoAccess.NotRequested))
        assertEquals(
            EnableResult.PhotoPermissionRequired(false),
            controller.enable(PhotoAccess.Denied(canAskAgain = false))
        )
        assertNotEnabled()
    }

    @Test
    fun disablingCancelsScheduledWorkAndPersists() {
        controller.enable(PhotoAccess.Granted(partial = false, location = true))

        controller.disable()

        assertFalse(reloaded().enabled)
        assertEquals(1, scheduler.cancelled)
    }

    @Test
    fun requireChargingPersists() {
        controller.setRequireCharging(true)

        assertTrue(reloaded().requireCharging)
        assertEquals(1, scheduler.pendingRescheduled)
    }

    @Test
    fun notificationPermissionIsRequestedOnlyOnAndroid13PlusWhenMissing() {
        assertTrue(AutoUploadPermissions.notificationRequestNeeded(Build.VERSION_CODES.TIRAMISU, granted = false))
        assertFalse(AutoUploadPermissions.notificationRequestNeeded(Build.VERSION_CODES.TIRAMISU, granted = true))
        assertFalse(AutoUploadPermissions.notificationRequestNeeded(Build.VERSION_CODES.S_V2, granted = false))
    }

    private fun assertNotEnabled() {
        val stored = reloaded()
        assertFalse(stored.enabled)
        assertNull(stored.baseline)
        assertEquals(0, scheduler.detectionScheduled)
    }
}
