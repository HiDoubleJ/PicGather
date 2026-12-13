package app.picgather.upload

import android.app.Activity
import app.picgather.auth.AccountState
import app.picgather.auth.AuthError
import app.picgather.auth.DriveAuthorization
import app.picgather.auth.SignInResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** AC-8: 로그인 + drive.file 권한 흐름과 원인 표시. Google API는 Fake로 대체한다. */
@RunWith(RobolectricTestRunner::class)
class UploadViewModelAuthTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val auth = FakeDriveAuth()
    private fun viewModel() =
        UploadViewModel(auth, FakePhotoLibrary(), FakeReader()::read, FakeUpload(), main.dispatcher)

    @Test
    fun signedOutInitially() {
        val state = viewModel().state.value

        assertEquals(AccountState.SignedOut, state.account)
        assertNull(state.authError)
    }

    @Test
    fun signInThenDriveGrantShowsAccount() {
        val vm = viewModel()

        vm.onSignInResult(SignInResult.Success("user@example.com"))

        assertEquals(AccountState.SignedIn("user@example.com"), vm.state.value.account)
        assertEquals(1, auth.authorizeCalls)
    }

    @Test
    fun consentIsRequestedThenGranted() {
        val sender = consentIntentSender()
        auth.next = DriveAuthorization.NeedsConsent(sender)
        val vm = viewModel()

        vm.onSignInResult(SignInResult.Success("user@example.com"))
        assertEquals(sender, vm.state.value.pendingConsent)
        assertEquals(AccountState.InProgress, vm.state.value.account)

        vm.onConsentLaunched()
        assertNull(vm.state.value.pendingConsent)
        vm.onConsentResult(Activity.RESULT_OK, null)

        assertEquals(AccountState.SignedIn("user@example.com"), vm.state.value.account)
    }

    @Test
    fun rejectedConsentShowsCause() {
        auth.next = DriveAuthorization.NeedsConsent(consentIntentSender())
        val vm = viewModel()
        vm.onSignInResult(SignInResult.Success("user@example.com"))

        vm.onConsentResult(Activity.RESULT_CANCELED, null)

        assertEquals(AccountState.SignedOut, vm.state.value.account)
        assertEquals(AuthError.ConsentDenied, vm.state.value.authError)
    }

    @Test
    fun authorizationFailureShowsCause() {
        auth.next = DriveAuthorization.Failed("boom")
        val vm = viewModel()

        vm.onSignInResult(SignInResult.Success("user@example.com"))

        assertEquals(AccountState.SignedOut, vm.state.value.account)
        assertEquals(AuthError.AuthorizationFailed("boom"), vm.state.value.authError)
    }

    @Test
    fun signInProblemsShowCause() {
        mapOf(
            SignInResult.Cancelled to AuthError.SignInCancelled,
            SignInResult.NoGoogleAccount to AuthError.NoGoogleAccount,
            SignInResult.NotConfigured to AuthError.NotConfigured,
            SignInResult.Failed("x") to AuthError.SignInFailed("x")
        ).forEach { (result, error) ->
            val vm = viewModel()
            vm.onSignInResult(result)
            assertEquals(result.toString(), error, vm.state.value.authError)
            assertEquals(AccountState.SignedOut, vm.state.value.account)
        }
        assertEquals(0, auth.authorizeCalls)
    }

    @Test
    fun retryClearsPreviousError() {
        val vm = viewModel()
        vm.onSignInResult(SignInResult.Cancelled)
        assertNotNull(vm.state.value.authError)

        vm.onSignInStarted()

        assertNull(vm.state.value.authError)
        assertEquals(AccountState.InProgress, vm.state.value.account)
    }
}
