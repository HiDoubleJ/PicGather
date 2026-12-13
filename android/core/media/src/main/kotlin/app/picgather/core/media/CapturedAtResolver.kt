package app.picgather.core.media

import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * 촬영 시각(capturedAt, RFC 3339) 결정 규칙 (AC-5):
 * ① EXIF `DateTimeOriginal` + `OffsetTimeOriginal`(없거나 형식이 틀리면 기기 시간대)
 * ② MediaStore `DATE_TAKEN`
 * 둘 다 없으면 null (호출자가 "촬영 시각 없음"으로 거부).
 */
internal object CapturedAtResolver {
    private val EXIF_DATE_TIME = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")

    fun resolve(
        exifDateTimeOriginal: String?,
        exifOffsetTimeOriginal: String?,
        dateTakenMillis: Long?,
        zone: ZoneId
    ): String? {
        val local = exifDateTimeOriginal?.let(::parseExifDateTime)
        val captured = when {
            local != null -> local.atOffset(exifOffsetTimeOriginal?.let(::parseOffset) ?: zone.rules.getOffset(local))

            dateTakenMillis != null && dateTakenMillis > 0 ->
                Instant.ofEpochMilli(dateTakenMillis).atZone(zone).toOffsetDateTime()

            else -> null
        }
        return captured?.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
    }

    // EXIF에 흔한 빈 값("0000:00:00 00:00:00", 공백)은 값이 없는 것으로 본다 (규칙 ②로 넘어감).
    private fun parseExifDateTime(value: String): LocalDateTime? = try {
        LocalDateTime.parse(value.trim(), EXIF_DATE_TIME)
    } catch (_: DateTimeParseException) {
        null
    }

    private fun parseOffset(value: String): ZoneOffset? = try {
        ZoneOffset.of(value.trim())
    } catch (_: DateTimeException) {
        null
    }
}
