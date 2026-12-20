package app.picgather.sync

import android.provider.MediaStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** AC-3: 업로드 작업은 실행할 때 MediaStore에서 사진을 다시 찾는다 (지워졌으면 영구 실패로 이어진다). */
@RunWith(RobolectricTestRunner::class)
class MediaStoreFindTest {
    private val provider = Robolectric.setupContentProvider(FakeMediaStoreProvider::class.java, MediaStore.AUTHORITY)
    private val photos = MediaStoreNewPhotos(RuntimeEnvironment.getApplication())

    @Test
    fun findsPhotoById() {
        provider.rows =
            listOf(FakeMediaStoreProvider.Row(42, "IMG_42.jpg", "image/jpeg", generation = 1, dateAdded = 1))

        val photo = photos.find(42L)

        assertEquals("IMG_42.jpg", photo?.displayName)
        assertEquals("_id = ?", provider.queries.single().selection)
        assertEquals(listOf("42"), provider.queries.single().args)
    }

    @Test
    fun missingPhotoIsNull() {
        assertNull(photos.find(42L))
    }
}
