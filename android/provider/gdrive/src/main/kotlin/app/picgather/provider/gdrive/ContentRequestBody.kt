package app.picgather.provider.gdrive

import java.io.IOException
import java.io.InputStream
import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink

private const val CHUNK_SIZE = 64 * 1024

/**
 * 원본 스트림을 [offset]부터 끝까지 메모리에 모두 올리지 않고 보낸다. 보낸 누적 바이트를 [onProgress]로 알린다.
 * 원본 읽기 실패는 [SourceReadException]으로 구분해 네트워크 오류와 섞지 않는다.
 */
internal class ContentRequestBody(
    private val mediaType: MediaType,
    private val totalSize: Long,
    private val offset: Long,
    private val open: () -> InputStream,
    private val onProgress: (Long, Long) -> Unit
) : RequestBody() {
    override fun contentType(): MediaType = mediaType

    override fun contentLength(): Long = totalSize - offset

    override fun writeTo(sink: BufferedSink) {
        val input = try {
            open().also { skipFully(it, offset) }
        } catch (e: IOException) {
            throw SourceReadException(e)
        }
        input.use {
            val buffer = ByteArray(CHUNK_SIZE)
            var sent = offset
            while (true) {
                val n = try {
                    it.read(buffer)
                } catch (e: IOException) {
                    throw SourceReadException(e)
                }
                if (n < 0) break
                sink.write(buffer, 0, n)
                sent += n
                onProgress(sent, totalSize)
            }
        }
    }

    /** 재개 위치까지 읽고 버린다 (InputStream 건너뛰기는 끝을 구분하지 못할 수 있어 직접 읽는다). */
    private fun skipFully(input: InputStream, count: Long) {
        val buffer = ByteArray(CHUNK_SIZE)
        var remaining = count
        while (remaining > 0) {
            val n = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
            if (n < 0) throw IOException("source ended before offset $count")
            remaining -= n
        }
    }
}

/** 사진 원본을 읽지 못했다 (네트워크 오류가 아님). */
class SourceReadException(cause: IOException) : IOException(cause.message, cause)
