package app.picgather.auth

import android.app.Activity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

/** AC-8: 서버 클라이언트 ID가 비어 있으면 Credential Manager를 부르지 않고 원인(설정 없음)을 돌려준다. */
@RunWith(RobolectricTestRunner::class)
class CredentialManagerSignInTest {
    @Test
    fun blankServerClientIdIsReportedAsNotConfigured() = runTest {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()

        assertEquals(SignInResult.NotConfigured, CredentialManagerSignIn(serverClientId = " ").signIn(activity))
    }
}
