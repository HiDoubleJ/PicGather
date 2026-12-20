package app.picgather.sync

/** 감지 한 번의 결과 (AC-2). */
sealed interface DetectionResult {
    data object Disabled : DetectionResult

    data class Scanned(val enqueued: Int, val filteredOut: Int, val baselineReset: Boolean) : DetectionResult
}

/** 기준점 이후 새 사진 → [BackupFilter] → 업로드 큐, 그리고 기준점 갱신 (AC-2). 작업 스레드에서 호출한다. */
class PhotoDetector(
    private val settings: AutoUploadSettingsStore,
    private val source: NewPhotoSource,
    private val filter: BackupFilter,
    private val scheduler: AutoUploadScheduler
) {
    fun detect(): DetectionResult {
        if (!settings.enabled) return DetectionResult.Disabled
        val baseline = checkNotNull(settings.baseline) { "auto upload is enabled without a baseline" }
        val scan = source.addedSince(baseline)
        val (targets, others) = scan.photos.partition(filter::isTarget)
        // 고유 작업 이름(KEEP)이 같은 사진의 중복 적재를 막는다. 큐에 넣은 뒤에 기준점을 옮긴다.
        targets.forEach { scheduler.enqueueUpload(it.id) }
        settings.baseline = scan.next
        return DetectionResult.Scanned(
            enqueued = targets.size,
            filteredOut = others.size,
            baselineReset = scan.baselineReset
        )
    }
}
