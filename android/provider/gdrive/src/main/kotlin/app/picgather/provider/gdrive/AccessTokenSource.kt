package app.picgather.provider.gdrive

/**
 * Drive `drive.file` 액세스 토큰 공급자. 앱은 토큰을 저장하지 않고 Play services 캐시에서 받는다 (AC-8).
 * 호출은 작업 스레드에서 블로킹으로 한다.
 */
interface AccessTokenSource {
    /** 현재 토큰. 받을 수 없으면 [DriveAuthorizationException]. */
    fun token(): String

    /** 401을 받은 [rejected] 토큰을 버리고 새 토큰을 받는다. 받을 수 없으면 [DriveAuthorizationException]. */
    fun refresh(rejected: String): String
}

/** 사용자 상호작용(동의) 없이는 토큰을 받을 수 없거나 인가가 실패했다. */
class DriveAuthorizationException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** 재시도 대기. 테스트에서 실제로 기다리지 않도록 주입한다. */
fun interface Sleeper {
    fun sleep(millis: Long)
}
