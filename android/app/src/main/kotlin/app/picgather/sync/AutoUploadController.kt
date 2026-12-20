package app.picgather.sync

import app.picgather.photos.PhotoAccess

/** 자동 업로드 켜기 결과 (AC-1). [Enabled] 외에는 켜지 않는다. */
sealed interface EnableResult {
    data object Enabled : EnableResult

    /** 사진 권한이 없다. [canAskAgain]이 false면 설정 화면으로 보낸다. */
    data class PhotoPermissionRequired(val canAskAgain: Boolean) : EnableResult

    /** 부분 접근(API 34+)에서는 새 사진이 보이지 않아 켜지 않는다. */
    data object FullAccessRequired : EnableResult

    /** `ACCESS_MEDIA_LOCATION`이 없으면 위치가 포함된 원본을 읽을 수 없어 켜지 않는다 (M1과 같음). */
    data object LocationRequired : EnableResult
}

/** 자동 업로드 켜기·끄기와 충전 조건 (AC-1). 블로킹 저장소·MediaStore 호출이 있으니 작업 스레드에서 부른다. */
class AutoUploadController(
    private val settings: AutoUploadSettingsStore,
    private val photos: NewPhotoSource,
    private val scheduler: AutoUploadScheduler,
    private val history: UploadHistoryStore
) {
    fun enable(access: PhotoAccess): EnableResult {
        val refused = when (access) {
            PhotoAccess.NotRequested -> EnableResult.PhotoPermissionRequired(canAskAgain = true)

            is PhotoAccess.Denied -> EnableResult.PhotoPermissionRequired(canAskAgain = access.canAskAgain)

            is PhotoAccess.Granted -> when {
                access.partial -> EnableResult.FullAccessRequired
                !access.location -> EnableResult.LocationRequired
                else -> null
            }
        }
        if (refused != null) return refused
        // 이미 켜져 있으면 기준점을 다시 잡지 않는다 (그 사이 사진을 건너뛰지 않도록).
        if (!settings.enabled) {
            settings.baseline = photos.currentBaseline()
            settings.enabled = true
        }
        scheduler.scheduleDetection()
        return EnableResult.Enabled
    }

    fun disable() {
        settings.enabled = false
        settings.baseline = null
        scheduler.cancelAll()
    }

    /** 앱에서 다시 로그인해 Drive 권한을 받았다 (AC-5). */
    fun onDriveAuthorized() {
        if (!settings.reauthRequired && history.parked().isEmpty()) return
        settings.reauthRequired = false
        // 대기 중이던 작업은 그대로 실행되고, 멈춘 사진은 같은 제약으로 다시 넣는다.
        history.takeParked().forEach { scheduler.enqueueUpload(it.mediaId) }
    }

    /** 실패 항목 다시 시도 (AC-6): 같은 제약으로 다시 예약한다. */
    fun retry(mediaId: Long) {
        history.removeFailure(mediaId)
        scheduler.enqueueUpload(mediaId)
    }

    fun setRequireCharging(required: Boolean) {
        settings.requireCharging = required
        scheduler.reschedulePendingUploads()
    }
}
