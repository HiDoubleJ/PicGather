package app.picgather.provider.gdrive

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request

private const val HTTP_RESUME_INCOMPLETE = 308

/** 응답 본문은 작은 JSON이라 문자열로 읽고 연결을 바로 닫는다. */
internal class HttpReply(val code: Int, val headers: Headers, val body: String) {
    val isSuccessful: Boolean get() = code in 200..299
    val isResumeIncomplete: Boolean get() = code == HTTP_RESUME_INCOMPLETE

    fun json(): JsonObject = Json.parseToJsonElement(body).jsonObject

    /**
     * Drive 오류 응답(`{"error":{"errors":[{"reason":...}]}}`)의 첫 reason. 형식이 다르면 null.
     * null이어도 오류는 응답 코드로 분류되어 실패로 남는다 (숨기지 않음).
     */
    fun errorReason(): String? = try {
        json()["error"]?.jsonObject?.get("errors")?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("reason")?.jsonPrimitive?.content
    } catch (_: IllegalArgumentException) {
        null
    }
}

/** 응답에서 값을 꺼내지 못했을 때. [UploadFailure.UnexpectedResponse]로 바뀐다. */
internal class UnexpectedResponseException(message: String, cause: Throwable? = null) : Exception(message, cause)

internal fun OkHttpClient.exchange(request: Request): HttpReply = newCall(request).execute().use { response ->
    HttpReply(response.code, response.headers, response.body.string())
}

internal fun HttpReply.requireId(): String = try {
    json()["id"]?.jsonPrimitive?.content
} catch (e: IllegalArgumentException) {
    // SerializationException도 IllegalArgumentException이다 (JSON 형식 오류, 필드 타입 불일치)
    throw UnexpectedResponseException("invalid JSON: ${e.message}", e)
} ?: throw UnexpectedResponseException("missing id")

internal fun HttpReply.firstFileId(): String? = try {
    json()["files"]?.jsonArray?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
} catch (e: IllegalArgumentException) {
    // SerializationException도 IllegalArgumentException이다 (JSON 형식 오류, 필드 타입 불일치)
    throw UnexpectedResponseException("invalid JSON: ${e.message}", e)
}

/** Drive 검색 쿼리 문자열 리터럴 이스케이프 (`\` → `\\`, `'` → `\'`). */
internal fun quote(value: String): String = "'" + value.replace("\\", "\\\\").replace("'", "\\'") + "'"
