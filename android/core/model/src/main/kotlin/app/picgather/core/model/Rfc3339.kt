package app.picgather.core.model

import java.time.YearMonth

/**
 * 계약의 `format: date-time` (RFC 3339) 검사.
 * 구분자 T, 시간대(Z 또는 ±hh:mm) 필수, 소수점 초 허용, 대소문자 t/z 허용 (RFC 3339 5.6 NOTE), 초 60(윤초) 허용.
 */
// SHARED-CANDIDATE: 검증(date-time). 사유: iOS·Backend에도 같은 규칙이 있고 Device.createdAt은 OOS-2로 아직 쓰지 않는다.
internal object Rfc3339 {
    private val DATE_TIME = Regex(
        """^(?<year>\d{4})-(?<month>\d{2})-(?<day>\d{2})[Tt]""" +
            """(?<hour>\d{2}):(?<minute>\d{2}):(?<second>\d{2})(\.\d+)?""" +
            """([Zz]|[+-](?<offsetHour>\d{2}):(?<offsetMinute>\d{2}))$"""
    )
    private val MONTH_RANGE = 1..12
    private const val MAX_HOUR = 23
    private const val MAX_MINUTE = 59
    private const val MAX_SECOND = 60

    fun isDateTime(value: String): Boolean {
        val groups = DATE_TIME.matchEntire(value)?.groups ?: return false
        fun int(name: String): Int = groups[name]?.value?.toInt() ?: 0
        val month = int("month")
        val day = int("day")
        return month in MONTH_RANGE &&
            day >= 1 &&
            YearMonth.of(int("year"), month).isValidDay(day) &&
            int("hour") <= MAX_HOUR &&
            int("minute") <= MAX_MINUTE &&
            int("second") <= MAX_SECOND &&
            int("offsetHour") <= MAX_HOUR &&
            int("offsetMinute") <= MAX_MINUTE
    }
}
