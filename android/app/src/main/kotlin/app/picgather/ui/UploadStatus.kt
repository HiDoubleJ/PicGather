package app.picgather.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.picgather.R
import app.picgather.upload.UploadError
import app.picgather.upload.UploadState

/** 업로드 진행률과 결과(성공 / 이미 올림 / 실패 원인). */
@Composable
internal fun UploadStatus(upload: UploadState) {
    when (upload) {
        UploadState.Idle -> Unit

        UploadState.Preparing -> Column {
            Text(stringResource(R.string.upload_preparing))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        is UploadState.Uploading -> Column {
            val fraction = if (upload.totalBytes > 0) upload.sentBytes.toFloat() / upload.totalBytes else 0f
            Text(stringResource(R.string.upload_progress, (fraction * 100).toInt()))
            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
        }

        is UploadState.Done -> Text(
            stringResource(if (upload.alreadyUploaded) R.string.upload_already else R.string.upload_done)
        )

        is UploadState.Failed -> ErrorText(uploadErrorMessage(upload.error))
    }
}

@Composable
private fun uploadErrorMessage(error: UploadError): String = when (error) {
    UploadError.LocationPermissionMissing -> stringResource(R.string.upload_error_location)

    UploadError.NotSignedIn -> stringResource(R.string.upload_error_not_signed_in)

    is UploadError.UnsupportedFormat -> stringResource(R.string.upload_error_unsupported, error.mimeType.orEmpty())

    UploadError.NoCaptureTime -> stringResource(R.string.upload_error_no_capture_time)

    UploadError.ReadFailed -> stringResource(R.string.upload_error_read)

    UploadError.Network -> stringResource(R.string.upload_error_network)

    UploadError.StorageQuotaExceeded -> stringResource(R.string.upload_error_quota)

    UploadError.Unauthorized -> stringResource(R.string.upload_error_unauthorized)

    is UploadError.TemporarilyUnavailable -> stringResource(R.string.upload_error_unavailable, error.httpCode)

    is UploadError.DriveError -> stringResource(
        R.string.upload_error_drive,
        error.httpCode?.toString().orEmpty(),
        error.detail.orEmpty()
    )
}
