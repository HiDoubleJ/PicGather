package app.picgather.sync

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import app.picgather.photos.PhotoAccess
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 자동 업로드 상태 (AC-6). */
enum class AutoUploadStatus { OFF, ON, REAUTH_REQUIRED, FULL_ACCESS_REQUIRED }

data class AutoUploadUiState(
    val enabled: Boolean = false,
    val requireCharging: Boolean = false,
    val status: AutoUploadStatus = AutoUploadStatus.OFF,
    /** 마지막 켜기 시도가 거부된 이유. 켜지면 지운다. */
    val refusal: EnableResult? = null,
    /** 실행을 기다리는 사진 (WorkManager 대기 + "권한 필요"로 멈춘 사진). */
    val pendingCount: Int = 0,
    val running: Boolean = false,
    val recentSuccessCount: Int = 0,
    val failures: List<FailureRecord> = emptyList()
)

/**
 * 자동 업로드 영역 상태와 동작 (AC-1, AC-6). 상태는 WorkManager `WorkInfo` Flow와 SharedPreferences 기록에서 읽는다.
 * 워커는 기록을 남긴 뒤 끝나므로 WorkInfo가 바뀔 때 기록도 다시 읽는다. 이 화면의 동작 뒤에도 다시 읽는다.
 */
class AutoUploadViewModel(
    private val controller: AutoUploadController,
    private val settings: AutoUploadSettingsStore,
    private val history: UploadHistoryStore,
    uploadWork: Flow<List<WorkInfo>>,
    private val io: CoroutineDispatcher
) : ViewModel() {
    private data class Local(val access: PhotoAccess? = null, val refusal: EnableResult? = null, val revision: Int = 0)

    private val local = MutableStateFlow(Local())

    val state: StateFlow<AutoUploadUiState> = combine(local, uploadWork) { l, infos -> build(l, infos) }
        .flowOn(io)
        .stateIn(viewModelScope, SharingStarted.Eagerly, build(Local(), emptyList()))

    /** 켜기 (AC-1). 결과로 UI가 권한 요청(사진, 알림)을 이어 간다. */
    fun enable(access: PhotoAccess, onResult: (EnableResult) -> Unit = {}) {
        viewModelScope.launch {
            val result = withContext(io) { controller.enable(access) }
            local.update {
                it.copy(
                    access = access,
                    refusal = result.takeUnless { r -> r == EnableResult.Enabled },
                    revision =
                        it.revision + 1
                )
            }
            onResult(result)
        }
    }

    fun disable() = act { controller.disable() }

    fun setRequireCharging(required: Boolean) = act { controller.setRequireCharging(required) }

    fun retry(failure: FailureRecord) = act { controller.retry(failure.mediaId) }

    /** 화면에 돌아올 때 현재 사진 권한 (설정에서 부분 접근으로 바꾼 경우 표시). */
    fun onPhotoAccess(access: PhotoAccess) = local.update { it.copy(access = access, revision = it.revision + 1) }

    private fun act(block: () -> Unit) {
        viewModelScope.launch {
            withContext(io) { block() }
            local.update { it.copy(refusal = null, revision = it.revision + 1) }
        }
    }

    private fun build(l: Local, infos: List<WorkInfo>): AutoUploadUiState {
        val enabled = settings.enabled
        val partial = (l.access as? PhotoAccess.Granted)?.partial == true
        val needsFullAccess = l.refusal == EnableResult.FullAccessRequired || (enabled && partial)
        val status = when {
            needsFullAccess -> AutoUploadStatus.FULL_ACCESS_REQUIRED
            !enabled -> AutoUploadStatus.OFF
            settings.reauthRequired -> AutoUploadStatus.REAUTH_REQUIRED
            else -> AutoUploadStatus.ON
        }
        val waiting = infos.count { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.BLOCKED }
        return AutoUploadUiState(
            enabled = enabled,
            requireCharging = settings.requireCharging,
            status = status,
            refusal = l.refusal,
            pendingCount = waiting + history.parked().size,
            running = infos.any { it.state == WorkInfo.State.RUNNING },
            recentSuccessCount = history.successes().size,
            failures = history.failures()
        )
    }
}
