package app.picgather.core.media

import java.io.InputStream

/** 업로드할 사진 원본. [open]은 호출할 때마다 처음부터 읽는 새 스트림을 준다. */
interface PhotoContent {
    /** MediaStore `DATE_TAKEN` (epoch ms). 없으면 null. */
    val dateTakenMillis: Long?

    fun open(): InputStream
}
