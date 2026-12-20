package app.picgather.sync

import android.os.Build
import android.provider.MediaStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** AC-2: 기준점(API 30+ generation + version, API 29 DATE_ADDED·_ID) 이후 추가된 사진 조회. MediaStore는 가짜 provider. */
@RunWith(RobolectricTestRunner::class)
class MediaStoreNewPhotosTest {
    private val provider = Robolectric.setupContentProvider(FakeMediaStoreProvider::class.java, MediaStore.AUTHORITY)
    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun api30BaselineIsCurrentGenerationAndVersion() {
        provider.version = "v7"
        provider.generation = 1_234L

        val baseline = MediaStoreNewPhotos(context, Build.VERSION_CODES.R).currentBaseline()

        assertEquals(MediaBaseline.Generation("v7", 1_234L, Long.MAX_VALUE), baseline)
    }

    @Test
    fun api30QueriesItemsAddedAfterBaselineInOrder() {
        provider.rows = listOf(
            FakeMediaStoreProvider.Row(11, "A.jpg", "image/jpeg", generation = 41, dateAdded = 0),
            FakeMediaStoreProvider.Row(12, "B.jpg", "image/jpeg", generation = 43, dateAdded = 0)
        )

        val scan = MediaStoreNewPhotos(context, Build.VERSION_CODES.R)
            .addedSince(MediaBaseline.Generation("v1", 40L, Long.MAX_VALUE))

        val query = provider.queries.single()
        assertEquals(MediaStore.Images.Media.EXTERNAL_CONTENT_URI.path, query.uri.path)
        assertEquals("(generation_added > ?) OR (generation_added = ? AND _id > ?)", query.selection)
        assertEquals(listOf("40", "40", Long.MAX_VALUE.toString()), query.args)
        assertEquals("generation_added ASC, _id ASC", query.sort)
        assertEquals(listOf(11L, 12L), scan.photos.map { it.id })
        assertEquals("A.jpg", scan.photos.first().displayName)
        assertEquals(MediaBaseline.Generation("v1", 43L, 12L), scan.next)
        assertEquals(false, scan.baselineReset)
    }

    @Test
    fun pendingItemHoldsBaselineSoItIsSeenWhenFinished() {
        provider.rows = listOf(
            FakeMediaStoreProvider.Row(11, "A.jpg", "image/jpeg", generation = 41, dateAdded = 0),
            FakeMediaStoreProvider.Row(12, "CAM.jpg", "image/jpeg", generation = 42, dateAdded = 0, pending = true),
            FakeMediaStoreProvider.Row(13, "C.jpg", "image/jpeg", generation = 44, dateAdded = 0)
        )

        val scan = MediaStoreNewPhotos(context, Build.VERSION_CODES.R)
            .addedSince(MediaBaseline.Generation("v1", 40L, Long.MAX_VALUE))

        assertEquals(listOf(11L, 13L), scan.photos.map { it.id })
        assertEquals(MediaBaseline.Generation("v1", 41L, 11L), scan.next)
    }

    @Test
    fun versionChangeResetsBaselineAndSkipsItems() {
        provider.version = "v2"
        provider.generation = 9L
        provider.rows = listOf(FakeMediaStoreProvider.Row(11, "A.jpg", "image/jpeg", generation = 41, dateAdded = 0))

        val scan = MediaStoreNewPhotos(context, Build.VERSION_CODES.R)
            .addedSince(MediaBaseline.Generation("v1", 40L, Long.MAX_VALUE))

        assertTrue(scan.photos.isEmpty())
        assertTrue(scan.baselineReset)
        assertEquals(MediaBaseline.Generation("v2", 9L, Long.MAX_VALUE), scan.next)
        assertTrue(provider.queries.isEmpty())
    }

    @Test
    fun api29UsesDateAddedAndId() {
        provider.rows = listOf(
            FakeMediaStoreProvider.Row(31, "D.jpg", "image/jpeg", generation = 0, dateAdded = 1_766_000_100)
        )

        val scan = MediaStoreNewPhotos(context, Build.VERSION_CODES.Q)
            .addedSince(MediaBaseline.DateAdded(1_766_000_000L, 30L))

        val query = provider.queries.single()
        assertEquals("(date_added > ?) OR (date_added = ? AND _id > ?)", query.selection)
        assertEquals(listOf("1766000000", "1766000000", "30"), query.args)
        assertEquals(listOf(31L), scan.photos.map { it.id })
        assertEquals(MediaBaseline.DateAdded(1_766_000_100L, 31L), scan.next)
    }

    @Test
    fun api29BaselineIsNewestRow() {
        provider.rows = listOf(
            FakeMediaStoreProvider.Row(30, "E.jpg", "image/jpeg", generation = 0, dateAdded = 1_766_000_000)
        )

        val baseline = MediaStoreNewPhotos(context, Build.VERSION_CODES.Q).currentBaseline()

        assertEquals(MediaBaseline.DateAdded(1_766_000_000L, 30L), baseline)
        assertEquals("date_added DESC, _id DESC", provider.queries.single().sort)
    }
}
