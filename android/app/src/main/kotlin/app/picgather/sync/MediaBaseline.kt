package app.picgather.sync

/**
 * 새 사진 판정 기준점 (AC-1, AC-2). MediaStore 항목을 (기준값, `_ID`) 순서로 보고 이보다 뒤에 추가된 항목만 새 사진이다.
 * [Generation]: API 30+ `GENERATION_ADDED`와 그 값이 유효한 MediaStore [version].
 * [DateAdded]: API 29 `DATE_ADDED`(초).
 */
sealed interface MediaBaseline {
    val key: Long
    val lastId: Long

    data class Generation(val version: String, override val key: Long, override val lastId: Long) : MediaBaseline

    data class DateAdded(override val key: Long, override val lastId: Long) : MediaBaseline
}
