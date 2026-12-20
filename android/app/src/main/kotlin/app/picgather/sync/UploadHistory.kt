package app.picgather.sync

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

private const val KEY_SUCCESSES = "successes"
private const val KEY_FAILURES = "failures"
private const val KEY_PARKED = "parked"
private const val MAX_SUCCESSES = 50
private const val F_ID = "id"
private const val F_NAME = "name"
private const val F_AT = "at"
private const val F_ALREADY = "already"
private const val F_REASON = "reason"
private const val F_DETAIL = "detail"

/** 영구 실패 사유 (AC-4). 화면에 그대로 보인다. */
enum class FailureReason {
    STORAGE_QUOTA_EXCEEDED,
    SOURCE_UNREADABLE,
    UNSUPPORTED_FORMAT,
    NO_CAPTURE_TIME,
    DRIVE_ERROR,
    UNEXPECTED_RESPONSE,

    /** 일시 실패가 최대 실행 횟수까지 이어졌다. */
    RETRIES_EXHAUSTED
}

data class SuccessRecord(val mediaId: Long, val displayName: String?, val alreadyUploaded: Boolean, val atMillis: Long)

data class FailureRecord(
    val mediaId: Long,
    val displayName: String?,
    val reason: FailureReason,
    val detail: String?,
    val atMillis: Long
)

/** Drive 권한이 없어 멈춘 사진 (AC-5). 다시 로그인하면 다시 예약한다. */
data class ParkedPhoto(val mediaId: Long, val displayName: String?)

/** 최근 성공·실패와 "권한 필요"로 멈춘 사진 기록 (AC-3~AC-6). */
interface UploadHistoryStore {
    fun recordSuccess(record: SuccessRecord)

    fun recordFailure(record: FailureRecord)

    fun removeFailure(mediaId: Long)

    fun park(photo: ParkedPhoto)

    /** 멈춘 사진 목록을 꺼내고 비운다. */
    fun takeParked(): List<ParkedPhoto>

    fun successes(): List<SuccessRecord>

    fun failures(): List<FailureRecord>

    fun parked(): List<ParkedPhoto>
}

/**
 * SharedPreferences + JSON(org.json, 플랫폼 내장) 구현 (refined-prd: WorkManager + 간단한 파일). 사진 1장마다 한 항목이며
 * 같은 사진은 마지막 기록만 남긴다. 성공은 최근 [MAX_SUCCESSES]건만 둔다. 토큰·계정 정보는 넣지 않는다.
 */
class UploadHistory(context: Context) : UploadHistoryStore {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    override fun recordSuccess(record: SuccessRecord) {
        val successes = (successes().filterNot { it.mediaId == record.mediaId } + record).takeLast(MAX_SUCCESSES)
        write(KEY_SUCCESSES, successes.map { it.toJson() })
        write(KEY_FAILURES, failures().filterNot { it.mediaId == record.mediaId }.map { it.toJson() })
    }

    @Synchronized
    override fun recordFailure(record: FailureRecord) {
        write(KEY_FAILURES, (failures().filterNot { it.mediaId == record.mediaId } + record).map { it.toJson() })
    }

    @Synchronized
    override fun removeFailure(mediaId: Long) {
        write(KEY_FAILURES, failures().filterNot { it.mediaId == mediaId }.map { it.toJson() })
    }

    @Synchronized
    override fun park(photo: ParkedPhoto) {
        write(KEY_PARKED, (parked().filterNot { it.mediaId == photo.mediaId } + photo).map { it.toJson() })
    }

    @Synchronized
    override fun takeParked(): List<ParkedPhoto> = parked().also { write(KEY_PARKED, emptyList()) }

    override fun successes(): List<SuccessRecord> = read(KEY_SUCCESSES) {
        SuccessRecord(getLong(F_ID), optName(), getBoolean(F_ALREADY), getLong(F_AT))
    }

    override fun failures(): List<FailureRecord> = read(KEY_FAILURES) {
        FailureRecord(
            mediaId = getLong(F_ID),
            displayName = optName(),
            reason = FailureReason.valueOf(getString(F_REASON)),
            detail = if (isNull(F_DETAIL)) null else getString(F_DETAIL),
            atMillis = getLong(F_AT)
        )
    }

    override fun parked(): List<ParkedPhoto> = read(KEY_PARKED) { ParkedPhoto(getLong(F_ID), optName()) }

    private fun <T> read(key: String, parse: JSONObject.() -> T): List<T> {
        val array = JSONArray(prefs.getString(key, null) ?: return emptyList())
        return List(array.length()) { array.getJSONObject(it).parse() }
    }

    private fun write(key: String, items: List<JSONObject>) {
        val json = JSONArray().apply { items.forEach(::put) }.toString()
        check(prefs.edit().putString(key, json).commit()) { "failed to persist upload history" }
    }

    companion object {
        const val PREFS_NAME = "picgather_auto_upload_history"
    }
}

private fun JSONObject.optName(): String? = if (isNull(F_NAME)) null else getString(F_NAME)

private fun SuccessRecord.toJson() = JSONObject()
    .put(F_ID, mediaId).put(F_NAME, displayName ?: JSONObject.NULL)
    .put(F_ALREADY, alreadyUploaded).put(F_AT, atMillis)

private fun FailureRecord.toJson() = JSONObject()
    .put(F_ID, mediaId).put(F_NAME, displayName ?: JSONObject.NULL).put(F_REASON, reason.name)
    .put(F_DETAIL, detail ?: JSONObject.NULL).put(F_AT, atMillis)

private fun ParkedPhoto.toJson() = JSONObject().put(F_ID, mediaId).put(F_NAME, displayName ?: JSONObject.NULL)
