package app.picgather.photos

import android.content.ContentResolver
import android.content.ContentUris
import android.provider.MediaStore
import app.picgather.core.media.PhotoContent
import java.io.FileNotFoundException
import java.io.InputStream

/**
 * MediaStore 이미지 목록과 원본 읽기 (AC-10). 부분 접근(API 34+)이면 MediaStore가 허용한 사진만 돌려준다.
 * 원본은 [MediaStore.setRequireOriginal]로 위치 EXIF를 포함해 읽는다 (`ACCESS_MEDIA_LOCATION` 필요).
 * 블로킹 I/O라 IO 디스패처에서 부른다.
 */
class MediaStorePhotoLibrary(private val resolver: ContentResolver) : PhotoLibrary {
    override suspend fun list(): List<PhotoItem> {
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.DATE_TAKEN
        )
        val sortOrder = "${MediaStore.Images.Media.DATE_TAKEN} DESC, ${MediaStore.Images.Media.DATE_ADDED} DESC"
        val cursor = resolver.query(collection, projection, null, null, sortOrder)
            ?: throw IllegalStateException("MediaStore query returned null")
        return cursor.use {
            val id = it.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val name = it.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val mime = it.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
            val taken = it.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            buildList {
                while (it.moveToNext()) {
                    val photoId = it.getLong(id)
                    add(
                        PhotoItem(
                            id = photoId,
                            uri = ContentUris.withAppendedId(collection, photoId),
                            displayName = it.getString(name),
                            mimeType = it.getString(mime),
                            dateTakenMillis = if (it.isNull(taken)) null else it.getLong(taken)
                        )
                    )
                }
            }
        }
    }

    override fun content(item: PhotoItem): PhotoContent = object : PhotoContent {
        override val dateTakenMillis: Long? = item.dateTakenMillis

        override fun open(): InputStream {
            val original = MediaStore.setRequireOriginal(item.uri)
            return try {
                resolver.openInputStream(original) ?: throw FileNotFoundException("cannot open $original")
            } catch (e: UnsupportedOperationException) {
                // ACCESS_MEDIA_LOCATION 없이 원본을 요청하면 플랫폼이 던진다. 위치 없는 바이트로 대신 올리지 않는다.
                throw SecurityException("ACCESS_MEDIA_LOCATION is required to read the original", e)
            }
        }
    }
}
