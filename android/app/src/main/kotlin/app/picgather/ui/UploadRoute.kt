package app.picgather.ui

import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import app.picgather.auth.CredentialManagerSignIn
import app.picgather.sync.AutoUploadViewModel
import app.picgather.upload.UploadViewModel
import kotlinx.coroutines.launch

/** ViewModel과 Android 결과 런처(로그인, 동의 화면)를 화면에 잇는다. */
@Composable
fun UploadRoute(
    viewModel: UploadViewModel,
    signIn: CredentialManagerSignIn,
    onRequestPhotos: () -> Unit,
    onOpenSettings: () -> Unit,
    autoUploadViewModel: AutoUploadViewModel,
    autoUploadActions: AutoUploadActions,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val autoUploadState by autoUploadViewModel.state.collectAsState()
    val activity = requireNotNull(LocalActivity.current) { "UploadRoute must be hosted by an Activity" }
    val scope = rememberCoroutineScope()

    val consentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        viewModel.onConsentResult(it.resultCode, it.data)
    }
    val pendingConsent = state.pendingConsent
    LaunchedEffect(pendingConsent) {
        if (pendingConsent != null) {
            viewModel.onConsentLaunched()
            consentLauncher.launch(IntentSenderRequest.Builder(pendingConsent).build())
        }
    }

    UploadScreen(
        state = state,
        actions = UploadActions(
            onSignIn = {
                viewModel.onSignInStarted()
                scope.launch { viewModel.onSignInResult(signIn.signIn(activity)) }
            },
            onRequestPhotos = onRequestPhotos,
            onOpenSettings = onOpenSettings,
            onUpload = viewModel::upload
        ),
        modifier = modifier,
        autoUpload = { signedIn ->
            AutoUploadSection(autoUploadState, canEnable = signedIn, actions = autoUploadActions)
        }
    )
}
