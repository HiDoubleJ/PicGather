package app.picgather.core.media

import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

/** 메모리 바이트로 사진 원본을 흉내 내는 테스트 대역. [failOpen]이면 읽기 실패를 흉내 낸다. */
class FakePhotoContent(
    private val bytes: ByteArray,
    override val dateTakenMillis: Long? = null,
    private val failOpen: Boolean = false
) : PhotoContent {
    var openCount = 0
        private set

    override fun open(): InputStream {
        openCount++
        if (failOpen) throw IOException("fake read failure")
        return ByteArrayInputStream(bytes)
    }
}
