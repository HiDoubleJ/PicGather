package app.picgather.sync

import androidx.work.Data
import androidx.work.WorkInfo
import app.picgather.photos.PhotoAccess
import app.picgather.upload.MainDispatcherRule
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** AC-6: 자동 업로드 영역 상태(꺼짐/켜짐/다시 로그인 필요/전체 접근 필요, 대기·진행·최근 성공·실패)와 다시 시도. */
@RunWith(RobolectricTestRunner::class)
class AutoUploadViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val settings = InMemorySettings()
    private val history = UploadHistory(RuntimeEnvironment.getApplication())
    private val scheduler = FakeScheduler()
    private val work = MutableStateFlow<List<WorkInfo>>(emptyList())
    private val full = PhotoAccess.Granted(partial = false, location = true)

    private fun viewModel() = AutoUploadViewModel(
        AutoUploadController(settings, FakeNewPhotoSource(), scheduler, history),
        settings,
        history,
        work,
        main.dispatcher
    )

    private fun info(state: WorkInfo.State) =
        WorkInfo(UUID.randomUUID(), state, setOf(WorkManagerAutoUploadScheduler.TAG_UPLOAD), Data.EMPTY)

    @Test
    fun offInitially() {
        assertEquals(AutoUploadUiState(), viewModel().state.value)
    }

    @Test
    fun enablingTurnsOn() {
        val vm = viewModel()
        var result: EnableResult? = null

        vm.enable(full) { result = it }

        assertEquals(EnableResult.Enabled, result)
        assertTrue(vm.state.value.enabled)
        assertEquals(AutoUploadStatus.ON, vm.state.value.status)
    }

    @Test
    fun partialAccessShowsFullAccessRequired() {
        val vm = viewModel()

        vm.enable(PhotoAccess.Granted(partial = true, location = true))

        assertFalse(vm.state.value.enabled)
        assertEquals(AutoUploadStatus.FULL_ACCESS_REQUIRED, vm.state.value.status)
        assertEquals(EnableResult.FullAccessRequired, vm.state.value.refusal)
    }

    @Test
    fun accessReducedToPartialWhileOnShowsFullAccessRequired() {
        val vm = viewModel()
        vm.enable(full)

        vm.onPhotoAccess(PhotoAccess.Granted(partial = true, location = true))

        assertEquals(AutoUploadStatus.FULL_ACCESS_REQUIRED, vm.state.value.status)
    }

    @Test
    fun reauthRequiredIsShown() {
        settings.enabled = true
        settings.baseline = MediaBaseline.DateAdded(0L, 0L)
        settings.reauthRequired = true

        assertEquals(AutoUploadStatus.REAUTH_REQUIRED, viewModel().state.value.status)
    }

    @Test
    fun queueAndHistoryCounts() {
        history.recordSuccess(SuccessRecord(1L, "A.jpg", false, 1L))
        history.recordSuccess(SuccessRecord(2L, "B.jpg", true, 2L))
        val failure = FailureRecord(3L, "C.jpg", FailureReason.STORAGE_QUOTA_EXCEEDED, null, 3L)
        history.recordFailure(failure)
        history.park(ParkedPhoto(4L, "D.jpg"))
        val vm = viewModel()

        work.value = listOf(
            info(WorkInfo.State.ENQUEUED),
            info(WorkInfo.State.ENQUEUED),
            info(WorkInfo.State.RUNNING),
            info(WorkInfo.State.SUCCEEDED)
        )

        val state = vm.state.value
        assertEquals(3, state.pendingCount)
        assertTrue(state.running)
        assertEquals(2, state.recentSuccessCount)
        assertEquals(listOf(failure), state.failures)
    }

    @Test
    fun retryReschedulesFailedPhoto() {
        val failure = FailureRecord(3L, "C.jpg", FailureReason.RETRIES_EXHAUSTED, "HTTP 503", 3L)
        history.recordFailure(failure)
        val vm = viewModel()

        vm.retry(failure)

        assertEquals(listOf(3L), scheduler.enqueued)
        assertTrue(vm.state.value.failures.isEmpty())
    }

    @Test
    fun chargingSwitch() {
        val vm = viewModel()

        vm.setRequireCharging(true)

        assertTrue(vm.state.value.requireCharging)
        assertTrue(settings.requireCharging)
    }

    @Test
    fun disablingTurnsOff() {
        val vm = viewModel()
        vm.enable(full)

        vm.disable()

        assertEquals(AutoUploadStatus.OFF, vm.state.value.status)
        assertEquals(1, scheduler.cancelled)
    }
}
