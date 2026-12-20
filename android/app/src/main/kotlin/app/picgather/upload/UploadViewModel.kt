package app.picgather.upload

import android.app.Activity
import android.content.Intent
import android.content.IntentSender
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.picgather.auth.AccountState
import app.picgather.auth.AuthError
import app.picgather.auth.DriveAuthorization
import app.picgather.auth.DriveAuthorizationGateway
import app.picgather.auth.SignInResult
import app.picgather.core.media.AssetReadResult
import app.picgather.core.media.PhotoContent
import app.picgather.core.model.MimeType
import app.picgather.photos.PhotoAccess
import app.picgather.photos.PhotoFormats
import app.picgather.photos.PhotoItem
import app.picgather.photos.PhotoLibrary
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "UploadViewModel"

data class UploadUiState(
    val account: AccountState = AccountState.SignedOut,
    val authError: AuthError? = null,
    val pendingConsent: IntentSender? = null,
    val photoAccess: PhotoAccess = PhotoAccess.NotRequested,
    val photos: List<PhotoItem> = emptyList(),
    val upload: UploadState = UploadState.Idle,
    val photosLoadFailed: Boolean = false
)

class UploadViewModel(
    private val driveAuth: DriveAuthorizationGateway,
    private val library: PhotoLibrary,
    private val readAsset: (PhotoContent, MimeType) -> AssetReadResult,
    private val relayUpload: RelayUpload,
    private val io: CoroutineDispatcher,
    /** Drive 권한을 받았을 때 (android-media-watch-queue AC-5: 멈춘 자동 업로드 재개). 작업 스레드에서 부른다. */
    private val onDriveAuthorized: () -> Unit = {}
) : ViewModel() {
    private val mutableState = MutableStateFlow(UploadUiState())
    val state: StateFlow<UploadUiState> = mutableState

    // 계정 이메일은 화면 표시용으로 메모리에만 둔다 (저장하지 않음).
    private var pendingEmail: String? = null

    /** 사진 권한 결과를 반영하고, 허용되었으면 (부분 접근이면 허용한 사진만) 목록을 읽는다. */
    fun onPhotoAccess(access: PhotoAccess) {
        mutableState.update {
            it.copy(photoAccess = access, photos = if (access is PhotoAccess.Granted) it.photos else emptyList())
        }
        if (access is PhotoAccess.Granted) refreshPhotos()
    }

    fun refreshPhotos() {
        viewModelScope.launch {
            val photos = try {
                withContext(io) { library.list() }
            } catch (e: SecurityException) {
                // 권한이 철회되었다. 빈 목록과 함께 원인을 표시한다.
                Log.w(TAG, "photo list failed", e)
                null
            }
            mutableState.update { it.copy(photos = photos.orEmpty(), photosLoadFailed = photos == null) }
        }
    }

    /** 사진 1장을 Drive 중계 폴더에 올린다. 진행 중에는 새 업로드를 받지 않는다. */
    fun upload(item: PhotoItem) {
        val current = state.value
        if (current.upload == UploadState.Preparing || current.upload is UploadState.Uploading) return
        val access = current.photoAccess
        val mimeType = PhotoFormats.contractMimeType(item.mimeType)
        val blocked = when {
            access !is PhotoAccess.Granted || !access.location -> UploadError.LocationPermissionMissing
            current.account !is AccountState.SignedIn -> UploadError.NotSignedIn
            mimeType == null -> UploadError.UnsupportedFormat(item.mimeType)
            else -> null
        }
        if (blocked != null || mimeType == null) {
            setUpload(UploadState.Failed(blocked ?: UploadError.UnsupportedFormat(item.mimeType)))
            return
        }
        setUpload(UploadState.Preparing)
        viewModelScope.launch {
            val result = withContext(io) { readAndUpload(item, mimeType) }
            setUpload(result)
        }
    }

    private fun readAndUpload(item: PhotoItem, mimeType: MimeType): UploadState {
        val content = library.content(item)
        return when (val read = readAsset(content, mimeType)) {
            AssetReadResult.NoCaptureTime -> UploadState.Failed(UploadError.NoCaptureTime)

            is AssetReadResult.ReadFailed -> {
                Log.w(TAG, "photo read failed", read.cause)
                UploadState.Failed(UploadError.ReadFailed)
            }

            is AssetReadResult.Success -> relayUpload.upload(
                read.asset,
                { sent, total -> setUpload(UploadState.Uploading(sent, total)) },
                content::open
            ).toUploadState()
        }
    }

    private fun setUpload(upload: UploadState) = mutableState.update { it.copy(upload = upload) }

    /** 로그인 버튼을 눌렀다. 이전 원인 표시를 지운다. */
    fun onSignInStarted() = mutableState.update { it.copy(account = AccountState.InProgress, authError = null) }

    fun onSignInResult(result: SignInResult) {
        when (result) {
            is SignInResult.Success -> {
                pendingEmail = result.email
                mutableState.update { it.copy(account = AccountState.InProgress, authError = null) }
                viewModelScope.launch { applyAuthorization(driveAuth.authorize()) }
            }

            SignInResult.Cancelled -> signedOut(AuthError.SignInCancelled)

            SignInResult.NoGoogleAccount -> signedOut(AuthError.NoGoogleAccount)

            SignInResult.NotConfigured -> signedOut(AuthError.NotConfigured)

            is SignInResult.Failed -> signedOut(AuthError.SignInFailed(result.detail))
        }
    }

    /** UI가 동의 화면을 띄웠다 (중복 실행 방지). */
    fun onConsentLaunched() = mutableState.update { it.copy(pendingConsent = null) }

    fun onConsentResult(resultCode: Int, data: Intent?) {
        if (resultCode != Activity.RESULT_OK) {
            signedOut(AuthError.ConsentDenied)
            return
        }
        viewModelScope.launch { applyAuthorization(driveAuth.resultFromConsent(data)) }
    }

    private fun applyAuthorization(result: DriveAuthorization) {
        when (result) {
            DriveAuthorization.Granted -> {
                mutableState.update {
                    it.copy(
                        account = AccountState.SignedIn(pendingEmail.orEmpty()),
                        authError = null,
                        pendingConsent = null
                    )
                }
                viewModelScope.launch(io) { onDriveAuthorized() }
            }

            is DriveAuthorization.NeedsConsent -> mutableState.update { it.copy(pendingConsent = result.intentSender) }

            is DriveAuthorization.Failed -> signedOut(AuthError.AuthorizationFailed(result.detail))
        }
    }

    private fun signedOut(error: AuthError) = mutableState.update {
        it.copy(account = AccountState.SignedOut, authError = error, pendingConsent = null)
    }
}
