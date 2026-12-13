package app.picgather.auth

import android.content.Context
import android.content.Intent
import app.picgather.provider.gdrive.AccessTokenSource
import app.picgather.provider.gdrive.DriveAuthorizationException
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import java.util.concurrent.ExecutionException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** ADR-0003: Drive는 drive.file 범위만 쓴다. */
const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"

/**
 * AuthorizationClient로 `drive.file` 권한과 액세스 토큰을 받는다 (AC-8).
 * 토큰은 Play services가 캐시·재발급하므로 앱은 저장하지 않고, 요청마다 [token]으로 받는다.
 * Play services 호출은 단위 테스트에서 실행할 수 없어 실기기 수동 QA(OOS-10)로 확인한다.
 */
class PlayServicesDriveAuthorization(context: Context, private val io: CoroutineDispatcher = Dispatchers.IO) :
    DriveAuthorizationGateway,
    AccessTokenSource {
    private val client: AuthorizationClient = Identity.getAuthorizationClient(context.applicationContext)
    private val request: AuthorizationRequest = AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
        .build()

    override suspend fun authorize(): DriveAuthorization = withContext(io) {
        try {
            toAuthorization(await(client.authorize(request)))
        } catch (e: DriveAuthorizationException) {
            DriveAuthorization.Failed(e.message)
        }
    }

    override suspend fun resultFromConsent(data: Intent?): DriveAuthorization {
        if (data == null) return DriveAuthorization.Failed("consent returned no data")
        return try {
            toAuthorization(client.getAuthorizationResultFromIntent(data))
        } catch (e: ApiException) {
            DriveAuthorization.Failed(e.message)
        }
    }

    /** 작업 스레드에서 호출한다 (블로킹). 동의가 다시 필요하면 [DriveAuthorizationException]. */
    override fun token(): String {
        val result = await(client.authorize(request))
        if (result.hasResolution()) throw DriveAuthorizationException("Drive consent is required again")
        return result.accessToken ?: throw DriveAuthorizationException("authorization returned no access token")
    }

    override fun refresh(rejected: String): String {
        await(client.clearToken(ClearTokenRequest.builder().setToken(rejected).build()))
        return token()
    }

    private fun toAuthorization(result: AuthorizationResult): DriveAuthorization {
        val pending = result.pendingIntent
        return when {
            result.hasResolution() && pending != null -> DriveAuthorization.NeedsConsent(pending.intentSender)
            result.accessToken != null -> DriveAuthorization.Granted
            else -> DriveAuthorization.Failed("authorization returned no access token")
        }
    }

    private fun <T> await(task: Task<T>): T = try {
        Tasks.await(task)
    } catch (e: ExecutionException) {
        throw DriveAuthorizationException(e.cause?.message ?: "authorization failed", e.cause ?: e)
    }
}
