package app.picgather

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.work.WorkManager
import app.picgather.auth.CredentialManagerSignIn
import app.picgather.auth.PlayServicesDriveAuthorization
import app.picgather.core.media.AssetReader
import app.picgather.core.media.DeviceIdStore
import app.picgather.photos.MediaStorePhotoLibrary
import app.picgather.provider.gdrive.DriveRelayUploader
import app.picgather.sync.AndroidReauthNotifier
import app.picgather.sync.AutoUploadController
import app.picgather.sync.AutoUploadSettings
import app.picgather.sync.AutoUploadTask
import app.picgather.sync.AutoUploadViewModel
import app.picgather.sync.BackupFilter
import app.picgather.sync.MediaStoreNewPhotos
import app.picgather.sync.PhotoDetector
import app.picgather.sync.SyncGraph
import app.picgather.sync.SyncWorkerFactory
import app.picgather.sync.UploadHistory
import app.picgather.sync.WorkManagerAutoUploadScheduler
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
    private val readAsset = AssetReader(deviceId = deviceIds::deviceId, zone = ZoneId::systemDefault)::read
    private val autoUploadSettings = AutoUploadSettings(appContext)
    private val newPhotos = MediaStoreNewPhotos(appContext)
    private val scheduler = WorkManagerAutoUploadScheduler({ WorkManager.getInstance(appContext) }, autoUploadSettings)
    private val syncGraph by lazy {
        SyncGraph(
            settings = autoUploadSettings,
            detector = PhotoDetector(autoUploadSettings, newPhotos, BackupFilter.SupportedFormats, scheduler),
            scheduler = scheduler,
            history = history,
            uploadTask = AutoUploadTask(
                find = newPhotos::find,
                content = MediaStorePhotoLibrary(appContext.contentResolver)::content,
                readAsset = readAsset,
                relayUpload = RelayUpload(uploader::upload)
            ),
            notifier = AndroidReauthNotifier(appContext)
        )
    }

    /** 자동 업로드 워커 팩토리 (android-media-watch-queue AC-3). */
    val workerFactory = SyncWorkerFactory { syncGraph }

    val signIn = CredentialManagerSignIn(BuildConfig.GOOGLE_SERVER_CLIENT_ID)

    private val history by lazy { UploadHistory(appContext) }
    private val autoUploadController by lazy {
        AutoUploadController(autoUploadSettings, newPhotos, scheduler, history)
    }

    val autoUploadViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            AutoUploadViewModel(
                autoUploadController,
                autoUploadSettings,
                history,
                scheduler.uploadWork(),
                Dispatchers.IO
            )
        }
    }

    val uploadViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            UploadViewModel(
                driveAuth = driveAuthorization,
                library = MediaStorePhotoLibrary(appContext.contentResolver),
                readAsset = readAsset,
                relayUpload = RelayUpload(uploader::upload),
                io = Dispatchers.IO,
                onDriveAuthorized = autoUploadController::onDriveAuthorized
            )
        }
    }
}
