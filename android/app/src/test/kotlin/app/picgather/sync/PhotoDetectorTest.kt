package app.picgather.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** AC-2: 기준점 이후 새 사진 중 지원 형식(M1 PhotoFormats = Asset v2 사진 MIME)만 큐에 넣고, 처리 뒤 기준점을 갱신한다. */
@RunWith(RobolectricTestRunner::class)
class PhotoDetectorTest {
    private val start = MediaBaseline.Generation("v1", 40L, Long.MAX_VALUE)
    private val settings = InMemorySettings(enabled = true, baseline = start)
    private val source = FakeNewPhotoSource()
    private val scheduler = FakeScheduler()
    private val detector = PhotoDetector(settings, source, BackupFilter.SupportedFormats, scheduler)

    @Test
    fun enqueuesSupportedNewPhotosAndAdvancesBaseline() {
        val next = MediaBaseline.Generation("v1", 45L, 104L)
        source.scan = {
            NewPhotoScan(
                photos = listOf(
                    newPhoto(101, "image/jpeg"),
                    newPhoto(102, "image/gif"),
                    newPhoto(103, "image/heic"),
                    newPhoto(104, "image/webp"),
                    newPhoto(105, "image/png"),
                    newPhoto(106, "image/x-adobe-dng")
                ),
                next = next
            )
        }

        val result = detector.detect()

        assertEquals(listOf(start), source.scannedFrom)
        assertEquals(listOf(101L, 103L, 104L, 105L), scheduler.enqueued)
        assertEquals(next, settings.baseline)
        assertEquals(DetectionResult.Scanned(enqueued = 4, filteredOut = 2, baselineReset = false), result)
    }

    @Test
    fun baselineResetIsReported() {
        val reset = MediaBaseline.Generation("v2", 3L, Long.MAX_VALUE)
        source.scan = { NewPhotoScan(emptyList(), reset, baselineReset = true) }

        val result = detector.detect()

        assertEquals(reset, settings.baseline)
        assertEquals(DetectionResult.Scanned(enqueued = 0, filteredOut = 0, baselineReset = true), result)
    }

    @Test
    fun disabledDoesNotScan() {
        settings.enabled = false

        assertEquals(DetectionResult.Disabled, detector.detect())
        assertTrue(source.scannedFrom.isEmpty())
        assertTrue(scheduler.enqueued.isEmpty())
    }
}
