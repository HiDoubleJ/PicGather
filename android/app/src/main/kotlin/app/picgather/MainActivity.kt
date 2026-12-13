package app.picgather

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
import app.picgather.ui.UploadRoute
import app.picgather.upload.UploadViewModel

private const val KEY_PERMISSION_REQUESTED = "photo_permission_requested"

class MainActivity : ComponentActivity() {
    private val dependencies by lazy { (application as PicGatherApplication).dependencies }
    private val viewModel: UploadViewModel by viewModels { dependencies.uploadViewModelFactory }

    // 요청 전에는 rationale이 항상 false라 영구 거부와 구분할 수 없다. 이번 실행(회전 포함)에서 요청했는지 기억한다.
    private var permissionRequested = false

    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permissionRequested = true
        viewModel.onPhotoAccess(currentPhotoAccess())
    }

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
                    onOpenSettings = ::openAppSettings
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // 설정 화면에서 권한을 바꾸고 돌아온 경우를 반영한다.
        val access = currentPhotoAccess()
        if (access != viewModel.state.value.photoAccess) viewModel.onPhotoAccess(access)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_PERMISSION_REQUESTED, permissionRequested)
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
