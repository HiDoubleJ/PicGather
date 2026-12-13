package app.picgather.auth

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/**
 * Credential Manager(Sign in with Google)로 계정을 확인한다 (AC-8). 계정 표시용이며 ID 토큰은 저장·로그하지 않는다.
 * [serverClientId]는 Google Cloud의 Web 클라이언트 ID (BuildConfig.GOOGLE_SERVER_CLIENT_ID). 비어 있으면 호출하지 않는다.
 */
class CredentialManagerSignIn(private val serverClientId: String) {
    suspend fun signIn(activity: Activity): SignInResult {
        if (serverClientId.isBlank()) return SignInResult.NotConfigured
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId).build())
            .build()
        return try {
            val credential = CredentialManager.create(activity).getCredential(activity, request).credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                SignInResult.Success(GoogleIdTokenCredential.createFrom(credential.data).id)
            } else {
                SignInResult.Failed("unexpected credential type: ${credential.type}")
            }
        } catch (_: GetCredentialCancellationException) {
            SignInResult.Cancelled
        } catch (_: NoCredentialException) {
            SignInResult.NoGoogleAccount
        } catch (e: GetCredentialException) {
            SignInResult.Failed(e.message)
        } catch (e: GoogleIdTokenParsingException) {
            SignInResult.Failed(e.message)
        }
    }
}
