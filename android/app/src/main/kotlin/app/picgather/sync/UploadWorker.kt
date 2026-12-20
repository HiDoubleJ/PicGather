package app.picgather.sync

import android.content.Context
import android.util.Log
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf

private const val TAG = "UploadWorker"

/** 일시 실패를 포함한 최대 실행 횟수 (refined-prd AC-4: 10회). */
const val MAX_UPLOAD_RUNS = 10

/**
 * MediaStore 사진 1장 = 작업 1개 업로드 (AC-3~AC-5). 제약(비종량 네트워크, 충전)·재시도 백오프·재부팅 보존은 WorkManager가 맡는다.
 * 포그라운드 서비스·expedited는 쓰지 않는다 (refined-prd OOS-8).
 */
class UploadWorker(context: Context, params: WorkerParameters, private val graph: SyncGraph) : Worker(context, params) {
    override fun doWork(): Result {
        val mediaId = inputData.getLong(KEY_MEDIA_ID, -1L)
        require(mediaId >= 0) { "upload work without media id" }
        // 다시 로그인할 때까지 남은 작업은 Drive를 부르지 않고 "권한 필요"로 멈춘다 (AC-5).
        if (graph.settings.reauthRequired) return park(mediaId, graph.uploadTask.photo(mediaId)?.displayName)
        return when (val outcome = graph.uploadTask.run(mediaId)) {
            is UploadOutcome.Done -> {
                graph.history.recordSuccess(
                    SuccessRecord(mediaId, outcome.photo.displayName, outcome.alreadyUploaded, graph.now())
                )
                Result.success()
            }

            is UploadOutcome.Transient -> if (runAttemptCount + 1 >= MAX_UPLOAD_RUNS) {
                fail(mediaId, outcome.photo.displayName, FailureReason.RETRIES_EXHAUSTED, outcome.detail)
            } else {
                Log.w(TAG, "transient upload failure (run ${runAttemptCount + 1}): ${outcome.detail}")
                Result.retry()
            }

            is UploadOutcome.Permanent -> fail(mediaId, outcome.photo?.displayName, outcome.reason, outcome.detail)

            is UploadOutcome.AuthRequired -> {
                graph.settings.reauthRequired = true
                graph.notifier.notifyReauthRequired()
                park(mediaId, outcome.photo.displayName)
            }
        }
    }

    private fun park(mediaId: Long, name: String?): Result {
        Log.w(TAG, "Drive authorization required: upload paused")
        graph.history.park(ParkedPhoto(mediaId, name))
        return Result.failure(workDataOf(KEY_PAUSED to true))
    }

    private fun fail(mediaId: Long, name: String?, reason: FailureReason, detail: String?): Result {
        Log.w(TAG, "upload failed: $reason $detail")
        graph.history.recordFailure(FailureRecord(mediaId, name, reason, detail, graph.now()))
        return Result.failure()
    }

    companion object {
        const val KEY_MEDIA_ID = "media_id"
        const val KEY_PAUSED = "paused_for_authorization"
    }
}
