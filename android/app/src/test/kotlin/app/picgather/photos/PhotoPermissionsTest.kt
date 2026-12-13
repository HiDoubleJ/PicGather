package app.picgather.photos

import android.Manifest.permission.ACCESS_MEDIA_LOCATION
import android.Manifest.permission.READ_EXTERNAL_STORAGE
import android.Manifest.permission.READ_MEDIA_IMAGES
import android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
import org.junit.Assert.assertEquals
import org.junit.Test

/** AC-9: API별 요청 권한과 결과 해석 (전체 / 부분 / 거부 / 영구 거부 / 위치 없음). */
class PhotoPermissionsTest {
    private fun evaluate(
        sdk: Int,
        granted: Set<String>,
        rationale: Set<String> = emptySet(),
        requested: Boolean = true
    ) = PhotoPermissions.evaluate(sdk, { it in granted }, { it in rationale }, requested)

    @Test
    fun requiredPermissionsDependOnApiLevel() {
        assertEquals(listOf(READ_EXTERNAL_STORAGE, ACCESS_MEDIA_LOCATION), PhotoPermissions.required(29))
        assertEquals(listOf(READ_EXTERNAL_STORAGE, ACCESS_MEDIA_LOCATION), PhotoPermissions.required(32))
        assertEquals(listOf(READ_MEDIA_IMAGES, ACCESS_MEDIA_LOCATION), PhotoPermissions.required(33))
        assertEquals(
            listOf(READ_MEDIA_IMAGES, READ_MEDIA_VISUAL_USER_SELECTED, ACCESS_MEDIA_LOCATION),
            PhotoPermissions.required(34)
        )
    }

    @Test
    fun notRequestedBeforeFirstPick() {
        assertEquals(PhotoAccess.NotRequested, evaluate(34, granted = emptySet(), requested = false))
    }

    @Test
    fun fullAccess() {
        assertEquals(
            PhotoAccess.Granted(partial = false, location = true),
            evaluate(33, setOf(READ_MEDIA_IMAGES, ACCESS_MEDIA_LOCATION))
        )
        assertEquals(
            PhotoAccess.Granted(partial = false, location = true),
            evaluate(29, setOf(READ_EXTERNAL_STORAGE, ACCESS_MEDIA_LOCATION))
        )
    }

    @Test
    fun partialAccessOnApi34() {
        assertEquals(
            PhotoAccess.Granted(partial = true, location = true),
            evaluate(34, setOf(READ_MEDIA_VISUAL_USER_SELECTED, ACCESS_MEDIA_LOCATION))
        )
    }

    @Test
    fun missingLocationPermissionIsVisible() {
        assertEquals(PhotoAccess.Granted(partial = false, location = false), evaluate(34, setOf(READ_MEDIA_IMAGES)))
    }

    @Test
    fun deniedCanBeAskedAgainWhenRationaleIsShown() {
        assertEquals(
            PhotoAccess.Denied(canAskAgain = true),
            evaluate(33, emptySet(), rationale = setOf(READ_MEDIA_IMAGES))
        )
    }

    @Test
    fun permanentlyDeniedNeedsSettings() {
        assertEquals(PhotoAccess.Denied(canAskAgain = false), evaluate(33, emptySet()))
        assertEquals(PhotoAccess.Denied(canAskAgain = false), evaluate(30, emptySet()))
    }
}
