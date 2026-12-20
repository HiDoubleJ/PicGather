package app.picgather.sync

/** 워커가 쓰는 의존성 묶음 (수동 주입, `AppDependencies`가 만든다). */
class SyncGraph(
    val settings: AutoUploadSettingsStore,
    val detector: PhotoDetector,
    val scheduler: AutoUploadScheduler,
    val history: UploadHistoryStore,
    val uploadTask: AutoUploadTask,
    val notifier: ReauthNotifier,
    val now: () -> Long = System::currentTimeMillis
)
