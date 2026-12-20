package app.picgather.sync

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters

/**
 * `PicGatherApplication`(Configuration.Provider)이 WorkManager에 넘기는 팩토리 (AC-3).
 * [graph]는 처음 워커를 만들 때 꺼낸다 (WorkManager 초기화와 의존성 생성이 서로를 부르지 않도록).
 */
class SyncWorkerFactory(private val graph: () -> SyncGraph) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters
    ): ListenableWorker? = when (workerClassName) {
        DetectWorker::class.java.name -> DetectWorker(appContext, workerParameters, graph())
        UploadWorker::class.java.name -> UploadWorker(appContext, workerParameters, graph())
        else -> null
    }
}
