package app.picgather.sync

/** 감지·업로드 작업 예약 경계 (운영: WorkManager). 테스트에서는 Fake로 바꾼다. */
interface AutoUploadScheduler {
    /** content URI 트리거 감지 작업과 주기 보정 작업을 등록한다 (이미 있으면 그대로 둔다). */
    fun scheduleDetection()

    /** content URI 트리거 감지 작업이 끝날 때 다음 트리거 작업을 다시 등록한다 (트리거는 일회성). */
    fun rescheduleTrigger()

    /** MediaStore [mediaId] 사진 업로드 작업. 같은 사진이 이미 대기 중이면 새로 넣지 않는다. */
    fun enqueueUpload(mediaId: Long)

    /** 대기 중인 업로드 작업을 현재 설정(충전 조건)으로 다시 예약한다. */
    fun reschedulePendingUploads()

    /** 감지·업로드 작업을 모두 취소한다. 이미 올린 사진은 그대로다. */
    fun cancelAll()
}
