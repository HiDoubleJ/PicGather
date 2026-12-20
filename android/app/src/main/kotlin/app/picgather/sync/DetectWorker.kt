package app.picgather.sync

import android.content.Context
import android.util.Log
import androidx.work.Worker
import androidx.work.WorkerParameters

private const val TAG = "DetectWorker"

/**
 * 새 사진 감지 작업 (AC-2). content URI 트리거 작업과 6시간 주기 보정 작업이 같은 로직을 쓴다.
 * 트리거는 일회성이라 처리를 마친 뒤 다시 등록하고, 주기 작업은 트리거 작업이 사라졌으면 되살린다.
 */
class DetectWorker(context: Context, params: WorkerParameters, private val graph: SyncGraph) : Worker(context, params) {
    override fun doWork(): Result {
        val detected = try {
            graph.detector.detect()
        } catch (e: SecurityException) {
            // 사진 권한이 철회되었다. 실패로 남기되 감시는 계속한다 (권한을 되돌리면 다음 감지에서 이어진다).
            Log.w(TAG, "photo access lost", e)
            null
        }
        if (detected is DetectionResult.Scanned && detected.baselineReset) {
            Log.w(TAG, "MediaStore version changed: baseline reset, photos added in between were skipped")
        }
        if (graph.settings.enabled) {
            if (inputData.getBoolean(KEY_FROM_TRIGGER, false)) {
                graph.scheduler.rescheduleTrigger()
            } else {
                graph.scheduler.scheduleDetection()
            }
        }
        return if (detected == null) Result.failure() else Result.success()
    }

    companion object {
        const val KEY_FROM_TRIGGER = "from_trigger"
    }
}
