package app.picgather.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.picgather.R
import app.picgather.auth.AccountState
import app.picgather.auth.AuthError
import app.picgather.core.designsystem.PgTheme
import app.picgather.upload.UploadUiState

/** 로그인 → 사진 권한 → 사진 1장 선택 → 업로드 진행·결과 (AC-8~10). */
@Composable
fun UploadScreen(
    state: UploadUiState,
    actions: UploadActions,
    modifier: Modifier = Modifier,
    autoUpload: @Composable (signedIn: Boolean) -> Unit = {}
) {
    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(PgTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(PgTheme.spacing.sm)
        ) {
            AccountSection(account = state.account, error = state.authError, onSignIn = actions.onSignIn)
            if (state.account is AccountState.SignedIn) {
                UploadStatus(upload = state.upload)
                // 아래 자동 업로드 영역이 밀려나지 않도록 사진 목록이 남은 높이만 쓴다 (android-media-watch-queue AC-6).
                Box(modifier = Modifier.weight(1f)) {
                    PhotoSection(
                        access = state.photoAccess,
                        photos = state.photos,
                        loadFailed = state.photosLoadFailed,
                        onRequestPhotos = actions.onRequestPhotos,
                        onOpenSettings = actions.onOpenSettings,
                        onPick = actions.onUpload
                    )
                }
            }
            autoUpload(state.account is AccountState.SignedIn)
        }
    }
}

@Composable
private fun AccountSection(account: AccountState, error: AuthError?, onSignIn: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PgTheme.spacing.sm)) {
        when (account) {
            AccountState.SignedOut -> Button(onClick = onSignIn) { Text(stringResource(R.string.sign_in)) }

            AccountState.InProgress -> CircularProgressIndicator()

            is AccountState.SignedIn -> Text(
                text = stringResource(R.string.signed_in_as, account.email),
                style = MaterialTheme.typography.titleMedium
            )
        }
        if (error != null) ErrorText(authErrorMessage(error))
    }
}

@Composable
internal fun ErrorText(message: String) {
    Text(text = message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun authErrorMessage(error: AuthError): String = when (error) {
    AuthError.SignInCancelled -> stringResource(R.string.auth_error_cancelled)
    AuthError.NoGoogleAccount -> stringResource(R.string.auth_error_no_account)
    AuthError.NotConfigured -> stringResource(R.string.auth_error_not_configured)
    is AuthError.SignInFailed -> stringResource(R.string.auth_error_sign_in_failed, error.detail.orEmpty())
    AuthError.ConsentDenied -> stringResource(R.string.auth_error_consent_denied)
    is AuthError.AuthorizationFailed -> stringResource(R.string.auth_error_authorization_failed, error.detail.orEmpty())
}
