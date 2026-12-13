package app.picgather.core.media

import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CapturedAtResolverTest {
    private val seoul = ZoneId.of("Asia/Seoul")

    @Test
    fun exifWithOffsetIsUsedAsIs() {
        assertEquals(
            "2026-11-18T23:41:07-05:00",
            CapturedAtResolver.resolve("2026:11:18 23:41:07", "-05:00", dateTakenMillis = 1L, zone = seoul)
        )
    }

    @Test
    fun exifWithoutOffsetUsesDeviceZone() {
        assertEquals(
            "2026-11-18T23:41:07+09:00",
            CapturedAtResolver.resolve("2026:11:18 23:41:07", null, dateTakenMillis = null, zone = seoul)
        )
    }

    @Test
    fun malformedExifOffsetFallsBackToDeviceZone() {
        assertEquals(
            "2026-11-18T23:41:07+09:00",
            CapturedAtResolver.resolve("2026:11:18 23:41:07", "  :  ", dateTakenMillis = null, zone = seoul)
        )
    }

    @Test
    fun missingOrInvalidExifFallsBackToDateTaken() {
        val dateTaken = 1_763_509_267_000L // 2025-11-18T23:41:07Z
        listOf(null, "", "0000:00:00 00:00:00", "    :  :     :  :  ").forEach { exif ->
            assertEquals(
                "exif=$exif",
                "2025-11-19T08:41:07+09:00",
                CapturedAtResolver.resolve(exif, null, dateTakenMillis = dateTaken, zone = seoul)
            )
        }
    }

    @Test
    fun noExifAndNoDateTakenIsNull() {
        assertNull(CapturedAtResolver.resolve(null, null, dateTakenMillis = null, zone = seoul))
        assertNull(CapturedAtResolver.resolve(null, null, dateTakenMillis = 0L, zone = seoul))
    }
}
