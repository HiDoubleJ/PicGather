package app.picgather.auth

import android.content.Intent
import android.content.IntentSender

/** Sign in with Google(Credential Manager) 결과. 계정 표시에만 쓰고 저장하지 않는다. */
sealed interface SignInResult {
    data class Success(val email: String) : SignInResult

    data object Cancelled : SignInResult

    /** 기기에 Google 계정이 없거나 고를 자격 증명이 없다. */
    data object NoGoogleAccount : SignInResult

    /** 서버(Web) 클라이언트 ID 설정이 비어 있다 (local.properties `picgather.googleServerClientId`). */
    data object NotConfigured : SignInResult

    data class Failed(val detail: String?) : SignInResult
}

/** `drive.file` 권한(AuthorizationClient) 결과. 토큰은 Play services가 캐시하고 앱은 저장하지 않는다. */
sealed interface DriveAuthorization {
    data object Granted : DriveAuthorization

    /** 사용자 동의 화면이 필요하다. UI가 [intentSender]를 실행한다. */
    data class NeedsConsent(val intentSender: IntentSender) : DriveAuthorization

    data class Failed(val detail: String?) : DriveAuthorization
}

/** Drive 권한 요청 경계. 테스트에서는 Fake로 바꾼다. */
interface DriveAuthorizationGateway {
    suspend fun authorize(): DriveAuthorization

    /** 동의 화면 결과 Intent를 해석한다. */
    suspend fun resultFromConsent(data: Intent?): DriveAuthorization
}

sealed interface AccountState {
    data object SignedOut : AccountState

    data object InProgress : AccountState

    data class SignedIn(val email: String) : AccountState
}

/** 화면에 보일 로그인·권한 실패 원인. */
sealed interface AuthError {
    data object SignInCancelled : AuthError

    data object NoGoogleAccount : AuthError

    data object NotConfigured : AuthError

    data class SignInFailed(val detail: String?) : AuthError

    data object ConsentDenied : AuthError

    data class AuthorizationFailed(val detail: String?) : AuthError
}
