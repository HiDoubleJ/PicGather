package app.picgather.upload

import app.picgather.auth.DriveAuthorization
import app.picgather.auth.SignInResult
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** android-media-watch-queue AC-5: 앱에서 다시 로그인해 Drive 권한을 받으면 자동 업로드 재개를 알린다. */
@RunWith(RobolectricTestRunner::class)
class UploadViewModelReauthTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val auth = FakeDriveAuth()
    private var authorized = 0
    private val vm = UploadViewModel(auth, FakePhotoLibrary(), FakeReader()::read, FakeUpload(), main.dispatcher) {
        authorized++
    }

    @Test
    fun driveGrantNotifiesAutoUpload() {
        vm.onSignInResult(SignInResult.Success("user@example.com"))

        assertEquals(1, authorized)
    }

    @Test
    fun failedAuthorizationDoesNot() {
        auth.next = DriveAuthorization.Failed("no")

        vm.onSignInResult(SignInResult.Success("user@example.com"))

        assertEquals(0, authorized)
    }
}
