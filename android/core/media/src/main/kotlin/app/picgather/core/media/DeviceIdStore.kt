package app.picgather.core.media

import android.content.Context
import java.security.SecureRandom
import java.util.Base64

private const val KEY_DEVICE_ID = "device_id"
private const val RANDOM_BYTES = 16

/**
 * Asset `sourceDeviceId`(계약 패턴 `^[A-Za-z0-9_-]{8,64}$`)를 설치마다 한 번 무작위로 만들어 SharedPreferences에 둔다.
 * 기기 등록(Device 계약 저장)은 M2 범위.
 */
class DeviceIdStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun deviceId(): String = prefs.getString(KEY_DEVICE_ID, null) ?: generate().also {
        check(prefs.edit().putString(KEY_DEVICE_ID, it).commit()) { "failed to persist device id" }
    }

    private fun generate(): String {
        val bytes = ByteArray(RANDOM_BYTES).also(SecureRandom()::nextBytes)
        // URL-safe Base64(패딩 없음)는 A-Z a-z 0-9 - _ 만 쓴다 → 22자
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    companion object {
        const val PREFS_NAME = "picgather_device"
    }
}
