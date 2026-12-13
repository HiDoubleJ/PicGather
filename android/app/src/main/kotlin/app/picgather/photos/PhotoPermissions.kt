package app.picgather.photos

import android.Manifest.permission.ACCESS_MEDIA_LOCATION
import android.Manifest.permission.READ_EXTERNAL_STORAGE
import android.Manifest.permission.READ_MEDIA_IMAGES
import android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
import android.os.Build

/** 사진 권한 상태 (AC-9). */
sealed interface PhotoAccess {
    /** 아직 요청하지 않았다. 첫 "사진 고르기" 때 요청한다. */
    data object NotRequested : PhotoAccess

    /**
     * [partial]: API 34+ 사용자가 고른 사진만 허용("더 선택" 안내).
     * [location]: `ACCESS_MEDIA_LOCATION`. 없으면 위치 EXIF가 지워진 바이트만 읽을 수 있어 업로드하지 않는다.
     */
    data class Granted(val partial: Boolean, val location: Boolean) : PhotoAccess

    /** [canAskAgain]이 false면 영구 거부 → "설정 열기". */
    data class Denied(val canAskAgain: Boolean) : PhotoAccess
}

/** API 수준별 사진 권한 목록과 요청 결과 해석. Android API는 람다로 받아 JVM 테스트가 가능하다. */
object PhotoPermissions {
    fun required(sdkInt: Int): List<String> = buildList {
        add(readPermission(sdkInt))
        if (sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) add(READ_MEDIA_VISUAL_USER_SELECTED)
        add(ACCESS_MEDIA_LOCATION)
    }

    /**
     * [requested]: 이번 실행에서 권한을 요청한 적이 있는가. 요청 전에는 rationale이 항상 false라
     * 영구 거부와 구분할 수 없으므로 요청 전에는 [PhotoAccess.NotRequested]로 본다.
     */
    fun evaluate(
        sdkInt: Int,
        isGranted: (String) -> Boolean,
        shouldShowRationale: (String) -> Boolean,
        requested: Boolean
    ): PhotoAccess {
        val read = readPermission(sdkInt)
        val location = isGranted(ACCESS_MEDIA_LOCATION)
        val partial = sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && isGranted(READ_MEDIA_VISUAL_USER_SELECTED)
        return when {
            isGranted(read) -> PhotoAccess.Granted(partial = false, location = location)
            partial -> PhotoAccess.Granted(partial = true, location = location)
            !requested -> PhotoAccess.NotRequested
            else -> PhotoAccess.Denied(canAskAgain = shouldShowRationale(read))
        }
    }

    private fun readPermission(sdkInt: Int): String =
        if (sdkInt >= Build.VERSION_CODES.TIRAMISU) READ_MEDIA_IMAGES else READ_EXTERNAL_STORAGE
}
