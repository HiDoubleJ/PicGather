package app.picgather.sync

import android.provider.MediaStore
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow

/** 누락 보정 주기 (refined-prd: 6시간). */
private const val PERIODIC_DETECT_HOURS = 6L

/** 일시 실패 재시도 시작 간격 (refined-prd AC-4: EXPONENTIAL 30초 = WorkManager 기본값). */
private const val BACKOFF_SECONDS = 30L

/**
 * WorkManager 예약 구현 (AC-2, AC-3). 큐는 WorkManager 자체다: 사진마다 고유 작업 이름 + [TAG_UPLOAD].
 * [workManager]는 처음 쓸 때 꺼낸다 (Application의 Configuration.Provider와 의존성 생성이 서로를 부르지 않도록).
 */
class WorkManagerAutoUploadScheduler(
    private val workManager: () -> WorkManager,
    private val settings: AutoUploadSettingsStore
) : AutoUploadScheduler {
    override fun scheduleDetection() {
        workManager().enqueueUniqueWork(DETECT_TRIGGER_WORK, ExistingWorkPolicy.KEEP, triggerRequest())
        val periodic = PeriodicWorkRequestBuilder<DetectWorker>(PERIODIC_DETECT_HOURS, TimeUnit.HOURS)
            .setInputData(workDataOf(DetectWorker.KEY_FROM_TRIGGER to false))
            .build()
        workManager().enqueueUniquePeriodicWork(DETECT_PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP, periodic)
    }

    override fun rescheduleTrigger() {
        // 실행 중인 자기 자신을 교체한다. 감지 처리를 마친 뒤에 부르므로 결과에는 영향이 없다.
        workManager().enqueueUniqueWork(DETECT_TRIGGER_WORK, ExistingWorkPolicy.REPLACE, triggerRequest())
    }

    override fun enqueueUpload(mediaId: Long) {
        workManager().enqueueUniqueWork(uploadWorkName(mediaId), ExistingWorkPolicy.KEEP, uploadRequest(mediaId))
    }

    /** 블로킹 조회(`get()`)가 있어 작업 스레드에서 부른다. 실행 중인 작업은 그대로 둔다. */
    override fun reschedulePendingUploads() {
        workManager().getWorkInfosByTag(TAG_UPLOAD).get()
            .filter { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.BLOCKED }
            .mapNotNull { mediaIdFromTags(it.tags) }
            .forEach { id ->
                workManager().enqueueUniqueWork(uploadWorkName(id), ExistingWorkPolicy.REPLACE, uploadRequest(id))
            }
    }

    /** 화면용 업로드 작업 상태 (AC-6). */
    fun uploadWork(): Flow<List<WorkInfo>> = workManager().getWorkInfosByTagFlow(TAG_UPLOAD)

    override fun cancelAll() {
        val wm = workManager()
        wm.cancelUniqueWork(DETECT_TRIGGER_WORK)
        wm.cancelUniqueWork(DETECT_PERIODIC_WORK)
        wm.cancelAllWorkByTag(TAG_UPLOAD)
    }

    private fun triggerRequest(): OneTimeWorkRequest = OneTimeWorkRequestBuilder<DetectWorker>()
        .setConstraints(
            Constraints.Builder()
                .addContentUriTrigger(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true)
                .build()
        )
        .setInputData(workDataOf(DetectWorker.KEY_FROM_TRIGGER to true))
        .build()

    private fun uploadRequest(mediaId: Long): OneTimeWorkRequest = OneTimeWorkRequestBuilder<UploadWorker>()
        .setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .setRequiresCharging(settings.requireCharging)
                .build()
        )
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
        .setInputData(workDataOf(UploadWorker.KEY_MEDIA_ID to mediaId))
        .addTag(TAG_UPLOAD)
        .addTag(mediaTag(mediaId))
        .build()

    companion object {
        const val DETECT_TRIGGER_WORK = "auto-upload-detect-trigger"
        const val DETECT_PERIODIC_WORK = "auto-upload-detect-periodic"
        const val TAG_UPLOAD = "auto-upload-photo"
        private const val MEDIA_TAG_PREFIX = "media:"

        fun uploadWorkName(mediaId: Long) = "auto-upload-photo-$mediaId"

        fun mediaTag(mediaId: Long) = "$MEDIA_TAG_PREFIX$mediaId"

        /** 작업 태그에서 MediaStore ID를 꺼낸다 (대기 작업을 같은 사진으로 다시 예약할 때). */
        fun mediaIdFromTags(tags: Set<String>): Long? =
            tags.firstOrNull { it.startsWith(MEDIA_TAG_PREFIX) }?.removePrefix(MEDIA_TAG_PREFIX)?.toLongOrNull()
    }
}
