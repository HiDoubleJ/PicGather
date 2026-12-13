package app.picgather

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.picgather.auth.CredentialManagerSignIn
import app.picgather.auth.PlayServicesDriveAuthorization
import app.picgather.core.media.AssetReader
import app.picgather.core.media.DeviceIdStore
import app.picgather.photos.MediaStorePhotoLibrary
import app.picgather.provider.gdrive.DriveRelayUploader
import app.picgather.upload.RelayUpload
import app.picgather.upload.UploadViewModel
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import okhttp3.OkHttpClient

/** 수동 주입 (Hilt 없음, refined-prd OOS-8). 앱 전체에서 한 벌만 만든다. */
class AppDependencies(context: Context) {
    private val appContext = context.applicationContext
    private val driveAuthorization = PlayServicesDriveAuthorization(appContext)
    private val deviceIds = DeviceIdStore(appContext)
    private val uploader = DriveRelayUploader(OkHttpClient(), driveAuthorization)

    val signIn = CredentialManagerSignIn(BuildConfig.GOOGLE_SERVER_CLIENT_ID)

    val uploadViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            UploadViewModel(
                driveAuth = driveAuthorization,
                library = MediaStorePhotoLibrary(appContext.contentResolver),
                readAsset = AssetReader(deviceId = deviceIds::deviceId, zone = ZoneId::systemDefault)::read,
                relayUpload = RelayUpload(uploader::upload),
                io = Dispatchers.IO
            )
        }
    }
}
