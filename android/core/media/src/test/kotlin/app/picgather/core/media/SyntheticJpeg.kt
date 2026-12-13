package app.picgather.core.media

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

/**
 * 테스트용 최소 JPEG (SOI + APP1 Exif + EOI). 실사진·실제 위치 EXIF를 쓰지 않기 위해 코드로 만든다.
 * Exif IFD에 DateTimeOriginal(0x9003)과 선택적으로 OffsetTimeOriginal(0x9011)만 넣는다.
 */
object SyntheticJpeg {
    private const val TAG_EXIF_IFD_POINTER = 0x8769
    private const val TAG_DATE_TIME_ORIGINAL = 0x9003
    private const val TAG_OFFSET_TIME_ORIGINAL = 0x9011
    private const val TYPE_ASCII: Short = 2
    private const val TYPE_LONG: Short = 4

    fun withExif(dateTimeOriginal: String?, offsetTimeOriginal: String? = null): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(0xFF.toByte(), 0xD8.toByte()))
        val tags = buildList {
            dateTimeOriginal?.let { add(TAG_DATE_TIME_ORIGINAL to ascii(it)) }
            offsetTimeOriginal?.let { add(TAG_OFFSET_TIME_ORIGINAL to ascii(it)) }
        }
        if (tags.isNotEmpty()) {
            val tiff = tiff(tags)
            val payload = "Exif".toByteArray() + byteArrayOf(0, 0) + tiff
            out.write(byteArrayOf(0xFF.toByte(), 0xE1.toByte()))
            out.write(ByteBuffer.allocate(2).putShort((payload.size + 2).toShort()).array())
            out.write(payload)
        }
        out.write(byteArrayOf(0xFF.toByte(), 0xD9.toByte()))
        return out.toByteArray()
    }

    private fun ascii(value: String): ByteArray = value.toByteArray(Charsets.US_ASCII) + 0

    private fun tiff(tags: List<Pair<Int, ByteArray>>): ByteArray {
        val ifd0Offset = 8
        val exifIfdOffset = ifd0Offset + 2 + 12 + 4
        val dataOffset = exifIfdOffset + 2 + 12 * tags.size + 4
        val size = dataOffset + tags.sumOf { it.second.size }
        val buf = ByteBuffer.allocate(size)
        buf.put("MM".toByteArray()).putShort(42).putInt(ifd0Offset)
        buf.putShort(1)
        buf.putShort(TAG_EXIF_IFD_POINTER.toShort()).putShort(TYPE_LONG).putInt(1).putInt(exifIfdOffset)
        buf.putInt(0)
        buf.putShort(tags.size.toShort())
        var next = dataOffset
        tags.forEach { (tag, value) ->
            buf.putShort(tag.toShort()).putShort(TYPE_ASCII).putInt(value.size).putInt(next)
            next += value.size
        }
        buf.putInt(0)
        tags.forEach { buf.put(it.second) }
        return buf.array()
    }
}
