package app.picgather

import android.app.Application
import androidx.work.Configuration

/** WorkManager는 기본 자동 초기화 대신 이 설정으로 필요할 때 초기화한다 (매니페스트에서 WorkManagerInitializer 제거). */
class PicGatherApplication :
    Application(),
    Configuration.Provider {
    val dependencies: AppDependencies by lazy { AppDependencies(this) }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(dependencies.workerFactory).build()
}
