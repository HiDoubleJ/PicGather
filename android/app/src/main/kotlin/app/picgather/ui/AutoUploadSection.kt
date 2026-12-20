package app.picgather.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.picgather.R
import app.picgather.core.designsystem.PgTheme
import app.picgather.sync.AutoUploadStatus
import app.picgather.sync.AutoUploadUiState
import app.picgather.sync.EnableResult
import app.picgather.sync.FailureReason
import app.picgather.sync.FailureRecord

/** 실패 목록에 보일 최근 항목 수. */
private const val MAX_VISIBLE_FAILURES = 5

/** 자동 업로드 영역 동작 모음. */
data class AutoUploadActions(
    val onToggle: (Boolean) -> Unit,
    val onRequireCharging: (Boolean) -> Unit,
    val onRetry: (FailureRecord) -> Unit,
    val onRequestPhotos: () -> Unit,
    val onOpenSettings: () -> Unit
)

/**
 * 자동 업로드 영역 (AC-1, AC-6): 켜기 스위치, 충전 중에만, 상태, 대기 수, 진행 중, 최근 성공, 실패 목록과 다시 시도.
 * [canEnable]이 false(로그인 전)면 켤 수 없고 끄기만 할 수 있다.
 */
@Composable
internal fun AutoUploadSection(state: AutoUploadUiState, canEnable: Boolean, actions: AutoUploadActions) {
    Column(verticalArrangement = Arrangement.spacedBy(PgTheme.spacing.xs)) {
        HorizontalDivider()
        SwitchRow(
            label = stringResource(R.string.auto_upload_title),
            checked = state.enabled,
            enabled = canEnable || state.enabled,
            onChange = actions.onToggle
        )
        SwitchRow(
            label = stringResource(R.string.auto_upload_require_charging),
            checked = state.requireCharging,
            enabled = true,
            onChange = actions.onRequireCharging
        )
        StatusText(state.status)
        RefusalNotice(state.refusal, actions)
        if (state.enabled) {
            Text(stringResource(R.string.auto_upload_pending, state.pendingCount))
            if (state.running) Text(stringResource(R.string.auto_upload_running))
            Text(stringResource(R.string.auto_upload_recent_success, state.recentSuccessCount))
        }
        FailureList(state.failures, actions.onRetry)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun StatusText(status: AutoUploadStatus) {
    when (status) {
        AutoUploadStatus.OFF -> Text(stringResource(R.string.auto_upload_status_off))
        AutoUploadStatus.ON -> Text(stringResource(R.string.auto_upload_status_on))
        AutoUploadStatus.REAUTH_REQUIRED -> ErrorText(stringResource(R.string.auto_upload_status_reauth))
        AutoUploadStatus.FULL_ACCESS_REQUIRED -> ErrorText(stringResource(R.string.auto_upload_status_full_access))
    }
}

@Composable
private fun RefusalNotice(refusal: EnableResult?, actions: AutoUploadActions) {
    val message = when (refusal) {
        null, EnableResult.Enabled -> return

        EnableResult.FullAccessRequired -> null

        // 상태 줄이 이미 안내한다.
        EnableResult.LocationRequired -> stringResource(R.string.photo_location_missing)

        is EnableResult.PhotoPermissionRequired -> stringResource(R.string.photo_permission_denied)
    }
    if (message != null) ErrorText(message)
    val canAsk = (refusal as? EnableResult.PhotoPermissionRequired)?.canAskAgain ?: true
    Row(horizontalArrangement = Arrangement.spacedBy(PgTheme.spacing.sm)) {
        if (canAsk) OutlinedButton(onClick = actions.onRequestPhotos) { Text(stringResource(R.string.request_again)) }
        OutlinedButton(onClick = actions.onOpenSettings) { Text(stringResource(R.string.open_settings)) }
    }
}

@Composable
private fun FailureList(failures: List<FailureRecord>, onRetry: (FailureRecord) -> Unit) {
    if (failures.isEmpty()) return
    Text(stringResource(R.string.auto_upload_failures, failures.size), style = MaterialTheme.typography.titleSmall)
    failures.takeLast(MAX_VISIBLE_FAILURES).reversed().forEach { failure ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PgTheme.spacing.sm)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(failure.displayName ?: failure.mediaId.toString())
                ErrorText(failureReasonMessage(failure.reason))
            }
            OutlinedButton(onClick = { onRetry(failure) }) { Text(stringResource(R.string.auto_upload_retry)) }
        }
    }
}

@Composable
private fun failureReasonMessage(reason: FailureReason): String = stringResource(
    when (reason) {
        FailureReason.STORAGE_QUOTA_EXCEEDED -> R.string.upload_error_quota
        FailureReason.SOURCE_UNREADABLE -> R.string.auto_upload_reason_unreadable
        FailureReason.UNSUPPORTED_FORMAT -> R.string.auto_upload_reason_unsupported
        FailureReason.NO_CAPTURE_TIME -> R.string.upload_error_no_capture_time
        FailureReason.DRIVE_ERROR -> R.string.auto_upload_reason_drive
        FailureReason.UNEXPECTED_RESPONSE -> R.string.auto_upload_reason_drive
        FailureReason.RETRIES_EXHAUSTED -> R.string.auto_upload_reason_retries
    }
)
