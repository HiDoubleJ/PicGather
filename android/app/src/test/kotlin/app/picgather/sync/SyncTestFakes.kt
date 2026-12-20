package app.picgather.sync

import android.net.Uri
import app.picgather.photos.PhotoItem
import app.picgather.upload.FakePhotoLibrary
import app.picgather.upload.FakeReader
import app.picgather.upload.FakeUpload
import org.robolectric.RuntimeEnvironment

/** 예약 호출을 기록하는 Fake (실제 WorkManager 없이 컨트롤러·감지 로직을 검증). */
class FakeScheduler : AutoUploadScheduler {
    var detectionScheduled = 0
    var pendingRescheduled = 0
    var triggerRescheduled = 0
    var cancelled = 0
    val enqueued = mutableListOf<Long>()

    override fun scheduleDetection() {
        detectionScheduled++
    }

    override fun rescheduleTrigger() {
        triggerRescheduled++
    }

    override fun enqueueUpload(mediaId: Long) {
        enqueued += mediaId
    }

    override fun reschedulePendingUploads() {
        pendingRescheduled++
    }

    override fun cancelAll() {
        cancelled++
    }
}

class FakeNewPhotoSource(var current: MediaBaseline = MediaBaseline.Generation("v1", 40L, Long.MAX_VALUE)) :
    NewPhotoSource {
    var scan: (MediaBaseline) -> NewPhotoScan = { NewPhotoScan(emptyList(), it) }
    val scannedFrom = mutableListOf<MediaBaseline>()
    val photos = mutableMapOf<Long, PhotoItem>()

    override fun currentBaseline(): MediaBaseline = current

    override fun addedSince(baseline: MediaBaseline): NewPhotoScan {
        scannedFrom += baseline
        return scan(baseline)
    }

    override fun find(mediaId: Long): PhotoItem? = photos[mediaId]
}

class InMemorySettings(
    override var enabled: Boolean = false,
    override var baseline: MediaBaseline? = null,
    override var requireCharging: Boolean = false,
    override var reauthRequired: Boolean = false
) : AutoUploadSettingsStore

fun newPhoto(id: Long, mime: String? = "image/jpeg", name: String = "IMG_$id.jpg") = PhotoItem(
    id = id,
    uri = Uri.parse("content://media/external/images/media/$id"),
    displayName = name,
    mimeType = mime,
    dateTakenMillis = 1_000L * id
)

fun testGraph(
    settings: AutoUploadSettingsStore = InMemorySettings(),
    source: FakeNewPhotoSource = FakeNewPhotoSource(),
    scheduler: AutoUploadScheduler = FakeScheduler(),
    history: UploadHistoryStore = UploadHistory(RuntimeEnvironment.getApplication()),
    library: FakePhotoLibrary = FakePhotoLibrary(),
    reader: FakeReader = FakeReader(),
    upload: FakeUpload = FakeUpload(),
    notifier: ReauthNotifier = FakeNotifier()
) = SyncGraph(
    settings = settings,
    detector = PhotoDetector(settings, source, BackupFilter.SupportedFormats, scheduler),
    scheduler = scheduler,
    history = history,
    uploadTask = AutoUploadTask(source::find, library::content, reader::read, upload),
    notifier = notifier,
    now = { NOW }
)

const val NOW = 1_766_200_000_000L

class FakeNotifier : ReauthNotifier {
    var notified = 0

    override fun notifyReauthRequired() {
        notified++
    }
}
