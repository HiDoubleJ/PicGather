package app.picgather.photos

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** AC-10: MediaStore 이미지 목록(최신순)과 위치 포함 원본 읽기(setRequireOriginal). MediaStore는 가짜 provider로 대체. */
@RunWith(RobolectricTestRunner::class)
class MediaStorePhotoLibraryTest {
    class FakeMediaProvider : ContentProvider() {
        var lastSortOrder: String? = null
        var lastQueryUri: Uri? = null
        val openedUris = mutableListOf<Uri>()
        var file: File? = null
        var failOriginal = false

        override fun onCreate() = true

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            args: Array<out String>?,
            sortOrder: String?
        ): Cursor {
            lastQueryUri = uri
            lastSortOrder = sortOrder
            return MatrixCursor(requireNotNull(projection)).apply {
                projection.associateWith { null }
                addRow(row(projection, 7L, "IMG_7.jpg", "image/jpeg", 2_000L))
                addRow(row(projection, 5L, "IMG_5.gif", "image/gif", null))
            }
        }

        private fun row(
            projection: Array<out String>,
            id: Long,
            name: String,
            mime: String,
            taken: Long?
        ): Array<Any?> = projection.map {
            when (it) {
                MediaStore.Images.Media._ID -> id
                MediaStore.Images.Media.DISPLAY_NAME -> name
                MediaStore.Images.Media.MIME_TYPE -> mime
                MediaStore.Images.Media.DATE_TAKEN -> taken
                else -> null
            }
        }.toTypedArray()

        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
            openedUris += uri
            if (failOriginal) throw UnsupportedOperationException("Caller must hold ACCESS_MEDIA_LOCATION")
            return ParcelFileDescriptor.open(requireNotNull(file), ParcelFileDescriptor.MODE_READ_ONLY)
        }

        override fun getType(uri: Uri): String? = null

        override fun insert(uri: Uri, values: ContentValues?): Uri? = null

        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0

        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
    }

    private val provider = Robolectric.setupContentProvider(FakeMediaProvider::class.java, MediaStore.AUTHORITY)
    private val library = MediaStorePhotoLibrary(RuntimeEnvironment.getApplication().contentResolver)

    @Test
    fun listsImagesNewestFirst() = runTest {
        val photos = library.list()

        assertEquals(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, provider.lastQueryUri)
        assertEquals(
            "${MediaStore.Images.Media.DATE_TAKEN} DESC, ${MediaStore.Images.Media.DATE_ADDED} DESC",
            provider.lastSortOrder
        )
        assertEquals(listOf(7L, 5L), photos.map { it.id })
        assertEquals(
            PhotoItem(
                7L,
                Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "7"),
                "IMG_7.jpg",
                "image/jpeg",
                2_000L
            ),
            photos.first()
        )
        assertEquals(null, photos[1].dateTakenMillis)
    }

    @Test
    fun contentReadsOriginalWithLocation() = runTest {
        val bytes = byteArrayOf(9, 8, 7, 6)
        provider.file = File.createTempFile("photo", ".jpg").apply {
            writeBytes(bytes)
            deleteOnExit()
        }
        val item = library.list().first()

        val content = library.content(item)
        val read = content.open().use { it.readBytes() }

        assertArrayEquals(bytes, read)
        assertEquals(2_000L, content.dateTakenMillis)
        assertEquals("1", provider.openedUris.single().getQueryParameter("requireOriginal"))
    }

    @Test
    fun originalWithoutLocationPermissionIsASecurityFailure() = runTest {
        provider.failOriginal = true
        val item = library.list().first()

        assertThrows(SecurityException::class.java) { library.content(item).open() }
    }
}
