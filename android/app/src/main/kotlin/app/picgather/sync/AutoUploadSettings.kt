package app.picgather.sync

import android.content.Context
import android.content.SharedPreferences

private const val KEY_ENABLED = "enabled"
private const val KEY_REQUIRE_CHARGING = "require_charging"
private const val KEY_REAUTH_REQUIRED = "reauth_required"
private const val KEY_BASELINE_KIND = "baseline_kind"
private const val KEY_BASELINE_VERSION = "baseline_version"
private const val KEY_BASELINE_KEY = "baseline_key"
private const val KEY_BASELINE_LAST_ID = "baseline_last_id"
private const val KIND_GENERATION = "generation"
private const val KIND_DATE_ADDED = "date_added"

/** 자동 업로드 설정 저장소 (AC-1). */
interface AutoUploadSettingsStore {
    var enabled: Boolean
    var baseline: MediaBaseline?
    var requireCharging: Boolean

    /** 백그라운드에서 Drive 토큰을 받지 못해 큐를 멈췄다 (AC-5). */
    var reauthRequired: Boolean
}

/**
 * SharedPreferences 구현 (refined-prd: DataStore 없음, `DeviceIdStore` 선례). 쓰기는 `commit`으로 바로 디스크에 남긴다
 * (워커 프로세스가 곧 끝날 수 있다). 작업 스레드에서 쓴다.
 */
class AutoUploadSettings(context: Context) : AutoUploadSettingsStore {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = write { putBoolean(KEY_ENABLED, value) }

    override var requireCharging: Boolean
        get() = prefs.getBoolean(KEY_REQUIRE_CHARGING, false)
        set(value) = write { putBoolean(KEY_REQUIRE_CHARGING, value) }

    override var reauthRequired: Boolean
        get() = prefs.getBoolean(KEY_REAUTH_REQUIRED, false)
        set(value) = write { putBoolean(KEY_REAUTH_REQUIRED, value) }

    override var baseline: MediaBaseline?
        get() {
            val key = prefs.getLong(KEY_BASELINE_KEY, 0L)
            val lastId = prefs.getLong(KEY_BASELINE_LAST_ID, 0L)
            return when (prefs.getString(KEY_BASELINE_KIND, null)) {
                KIND_GENERATION -> MediaBaseline.Generation(
                    version = checkNotNull(prefs.getString(KEY_BASELINE_VERSION, null)) { "baseline version missing" },
                    key = key,
                    lastId = lastId
                )

                KIND_DATE_ADDED -> MediaBaseline.DateAdded(key = key, lastId = lastId)

                else -> null
            }
        }
        set(value) = write {
            when (value) {
                null -> remove(KEY_BASELINE_KIND).remove(KEY_BASELINE_VERSION)

                is MediaBaseline.Generation -> putString(KEY_BASELINE_KIND, KIND_GENERATION)
                    .putString(KEY_BASELINE_VERSION, value.version)

                is MediaBaseline.DateAdded -> putString(KEY_BASELINE_KIND, KIND_DATE_ADDED).remove(KEY_BASELINE_VERSION)
            }
            if (value != null) putLong(KEY_BASELINE_KEY, value.key).putLong(KEY_BASELINE_LAST_ID, value.lastId)
        }

    private fun write(block: SharedPreferences.Editor.() -> Unit) {
        check(prefs.edit().apply(block).commit()) { "failed to persist auto upload settings" }
    }

    companion object {
        const val PREFS_NAME = "picgather_auto_upload"
    }
}
