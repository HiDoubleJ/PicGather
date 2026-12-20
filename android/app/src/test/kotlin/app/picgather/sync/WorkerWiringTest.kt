package app.picgather.sync

import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** AC-3: 워커 의존성은 PicGatherApplication(Configuration.Provider)의 WorkerFactory가 AppDependencies에서 넘긴다. */
@RunWith(RobolectricTestRunner::class)
class WorkerWiringTest {
    private val app = RuntimeEnvironment.getApplication()

    @Test
    fun applicationProvidesWorkerFactoryForSyncWorkers() {
        val factory = (app as Configuration.Provider).workManagerConfiguration.workerFactory
        WorkManagerTestInitHelper.initializeTestWorkManager(
            app,
            Configuration.Builder().setExecutor(SynchronousExecutor()).setWorkerFactory(factory).build()
        )

        assertTrue(TestListenableWorkerBuilder<UploadWorker>(app).setWorkerFactory(factory).build() is UploadWorker)
        assertTrue(TestListenableWorkerBuilder<DetectWorker>(app).setWorkerFactory(factory).build() is DetectWorker)
    }
}
