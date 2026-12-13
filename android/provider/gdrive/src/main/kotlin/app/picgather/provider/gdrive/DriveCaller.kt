package app.picgather.provider.gdrive

import java.io.IOException
import okhttp3.OkHttpClient
import okhttp3.Request

private const val MAX_RETRIES = 3
private const val BASE_BACKOFF_MS = 1_000L
private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_FORBIDDEN = 403
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val HTTP_SERVER_ERROR = 500
private val RATE_LIMIT_REASONS = setOf("userRateLimitExceeded", "rateLimitExceeded")
private const val STORAGE_QUOTA_REASON = "storageQuotaExceeded"

/**
 * 업로드 1회 동안의 Drive 호출 정책 (AC-7, Drive 오류 처리 가이드):
 * - 401: 토큰을 한 번만 새로 받아 다시 보낸다. 다시 401이면 [UploadFailure.Unauthorized].
 * - 429, 5xx, 403 rate limit: 지수 백오프(1s, 2s, 4s)로 최대 3번 재시도. 그래도 실패하면 [UploadFailure.RetriesExhausted].
 * - 403 storageQuotaExceeded: 재시도 없이 [UploadFailure.StorageQuotaExceeded].
 * - 네트워크 오류: 재시도 없이 [UploadFailure.Network]. 원본 읽기 실패는 [UploadFailure.SourceUnreadable].
 * 최종 실패는 [DriveCallFailed]로 던진다.
 */
internal class DriveCaller(
    private val client: OkHttpClient,
    private val tokens: AccessTokenSource,
    private val sleeper: Sleeper
) {
    private var token: String? = null
    private var reauthorized = false

    /** 한 요청을 재시도 정책과 함께 보낸다. 성공(2xx) 응답만 돌려준다. */
    fun call(build: (String) -> Request): HttpReply = retrying { send(build) }

    /** [block]이 돌려준 응답이 재시도 대상이면 기다렸다가 시도 번호를 올려 다시 부른다. */
    fun retrying(block: (attempt: Int) -> HttpReply): HttpReply {
        var attempt = 0
        while (true) {
            val reply = block(attempt)
            if (reply.isSuccessful) return reply
            nonRetryableFailure(reply)?.let { throw DriveCallFailed(it) }
            if (attempt >= MAX_RETRIES) throw DriveCallFailed(UploadFailure.RetriesExhausted(reply.code))
            sleeper.sleep(BASE_BACKOFF_MS shl attempt)
            attempt++
        }
    }

    /** 재시도 없이 한 번 보낸다 (401이면 토큰을 한 번 새로 받아 다시 보냄). 응답 코드 판단은 호출자 몫. */
    fun send(build: (String) -> Request): HttpReply {
        val first = exchange(build(currentToken()))
        if (first.code != HTTP_UNAUTHORIZED) return first
        if (reauthorized) throw DriveCallFailed(UploadFailure.Unauthorized)
        reauthorized = true
        val fresh = authorize { tokens.refresh(checkNotNull(token)) }.also { token = it }
        return exchange(build(fresh)).also {
            if (it.code == HTTP_UNAUTHORIZED) throw DriveCallFailed(UploadFailure.Unauthorized)
        }
    }

    private fun currentToken(): String = token ?: authorize(tokens::token).also { token = it }

    private fun authorize(fetch: () -> String): String = try {
        fetch()
    } catch (_: DriveAuthorizationException) {
        throw DriveCallFailed(UploadFailure.Unauthorized)
    }

    private fun exchange(request: Request): HttpReply = try {
        client.exchange(request)
    } catch (e: SourceReadException) {
        throw DriveCallFailed(UploadFailure.SourceUnreadable(e))
    } catch (e: IOException) {
        throw DriveCallFailed(UploadFailure.Network(e))
    }

    /** 재시도 대상이면 null. */
    private fun nonRetryableFailure(reply: HttpReply): UploadFailure? {
        val reason = if (reply.code == HTTP_FORBIDDEN) reply.errorReason() else null
        return when {
            reply.isResumeIncomplete -> null
            reply.code == HTTP_TOO_MANY_REQUESTS || reply.code >= HTTP_SERVER_ERROR -> null
            reason in RATE_LIMIT_REASONS -> null
            reason == STORAGE_QUOTA_REASON -> UploadFailure.StorageQuotaExceeded
            reply.code == HTTP_UNAUTHORIZED -> UploadFailure.Unauthorized
            else -> UploadFailure.Http(reply.code, reply.errorReason())
        }
    }
}

/** 한 요청이 최종 실패했음을 업로드 흐름 밖으로 전달한다. */
internal class DriveCallFailed(val failure: UploadFailure) : Exception(failure.toString())
