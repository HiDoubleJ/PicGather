package app.picgather.sync

import android.os.Build

/** 자동 업로드를 켤 때 요청할 알림 권한 (AC-1). 거부해도 자동 업로드는 켜진다. */
object AutoUploadPermissions {
    /** `POST_NOTIFICATIONS`는 Android 13(API 33)부터 런타임 권한이다. */
    fun notificationRequestNeeded(sdkInt: Int, granted: Boolean): Boolean =
        sdkInt >= Build.VERSION_CODES.TIRAMISU && !granted
}
