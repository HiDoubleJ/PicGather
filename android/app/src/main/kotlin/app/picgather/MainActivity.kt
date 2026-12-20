package app.picgather

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import app.picgather.core.designsystem.PicGatherTheme
import app.picgather.photos.PhotoAccess
import app.picgather.photos.PhotoPermissions
import app.picgather.sync.AutoUploadPermissions
import app.picgather.sync.AutoUploadViewModel
import app.picgather.sync.EnableResult
import app.picgather.ui.AutoUploadActions
import app.picgather.ui.UploadRoute
import app.picgather.upload.UploadViewModel

private const val KEY_PERMISSION_REQUESTED = "photo_permission_requested"

class MainActivity : ComponentActivity() {
    private val dependencies by lazy { (application as PicGatherApplication).dependencies }
    private val viewModel: UploadViewModel by viewModels { dependencies.uploadViewModelFactory }
    private val autoUploadViewModel: AutoUploadViewModel by viewModels { dependencies.autoUploadViewModelFactory }

    // 자동 업로드를 켜려다 사진 권한을 요청했다. 결과가 오면 한 번만 다시 켜 본다 (android-media-watch-queue AC-1).
    private var enableAutoUploadAfterPermission = false

    // 요청 전에는 rationale이 항상 false라 영구 거부와 구분할 수 없다. 이번 실행(회전 포함)에서 요청했는지 기억한다.
    private var permissionRequested = false

    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permissionRequested = true
        val access = currentPhotoAccess()
        viewModel.onPhotoAccess(access)
        autoUploadViewModel.onPhotoAccess(access)
        if (enableAutoUploadAfterPermission) {
            enableAutoUploadAfterPermission = false
            autoUploadViewModel.enable(access, ::onAutoUploadEnableResult)
        }
    }

    // 거부해도 자동 업로드는 켜진 채로 두고 화면 상태로만 알린다 (AC-1). 결과로 할 일이 없다.
    private val notificationLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissionRequested = savedInstanceState?.getBoolean(KEY_PERMISSION_REQUESTED) ?: false
        enableEdgeToEdge()
        setContent {
            PicGatherTheme {
                UploadRoute(
                    viewModel = viewModel,
                    signIn = dependencies.signIn,
                    onRequestPhotos = ::requestPhotoPermissions,
                    onOpenSettings = ::openAppSettings,
                    autoUploadViewModel = autoUploadViewModel,
                    autoUploadActions = AutoUploadActions(
                        onToggle = ::onAutoUploadToggle,
                        onRequireCharging = autoUploadViewModel::setRequireCharging,
                        onRetry = autoUploadViewModel::retry,
                        onRequestPhotos = ::requestPhotoPermissions,
                        onOpenSettings = ::openAppSettings
                    )
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // 설정 화면에서 권한을 바꾸고 돌아온 경우를 반영한다.
        val access = currentPhotoAccess()
        if (access != viewModel.state.value.photoAccess) viewModel.onPhotoAccess(access)
        autoUploadViewModel.onPhotoAccess(access)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_PERMISSION_REQUESTED, permissionRequested)
    }

    private fun onAutoUploadToggle(enable: Boolean) {
        if (enable) {
            autoUploadViewModel.enable(
                currentPhotoAccess(),
                ::onAutoUploadEnableResult
            )
        } else {
            autoUploadViewModel.disable()
        }
    }

    private fun onAutoUploadEnableResult(result: EnableResult) {
        when (result) {
            EnableResult.Enabled -> requestNotificationsIfNeeded()

            is EnableResult.PhotoPermissionRequired -> if (result.canAskAgain && !permissionRequested) {
                enableAutoUploadAfterPermission = true
                requestPhotoPermissions()
            }

            EnableResult.FullAccessRequired, EnableResult.LocationRequired -> Unit // 화면이 안내와 다시 요청·설정 이동을 보인다.
        }
    }

    private fun requestNotificationsIfNeeded() {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PERMISSION_GRANTED
        if (AutoUploadPermissions.notificationRequestNeeded(Build.VERSION.SDK_INT, granted)) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun requestPhotoPermissions() {
        permissionLauncher.launch(PhotoPermissions.required(Build.VERSION.SDK_INT).toTypedArray())
    }

    private fun currentPhotoAccess(): PhotoAccess = PhotoPermissions.evaluate(
        sdkInt = Build.VERSION.SDK_INT,
        isGranted = { ContextCompat.checkSelfPermission(this, it) == PERMISSION_GRANTED },
        shouldShowRationale = ::shouldShowRequestPermissionRationale,
        requested = permissionRequested
    )

    private fun openAppSettings() {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }
}
