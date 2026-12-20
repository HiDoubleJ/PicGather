package app.picgather.sync

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import app.picgather.photos.PhotoItem

private const val ORDER_ASC = "ASC"
private const val ORDER_DESC = "DESC"

/**
 * MediaStore 이미지에서 기준점 이후 추가된 사진을 찾는다 (AC-2).
 * API 30+는 `GENERATION_ADDED`(시계 변경에 영향 없음)와 `getVersion`, API 29는 `DATE_ADDED`(초)를 쓴다. 같은 값은 `_ID`로 가른다.
 * 기록 중인(`IS_PENDING`) 항목도 함께 조회해, 그 항목 앞에서 기준점을 멈춘다 → 기록이 끝난 뒤 다음 감지에서 잡힌다.
 * 블로킹 I/O라 작업 스레드에서 부른다.
 */
class MediaStoreNewPhotos(context: Context, sdkInt: Int = Build.VERSION.SDK_INT) : NewPhotoSource {
    private val appContext = context.applicationContext
    private val resolver: ContentResolver = appContext.contentResolver
    private val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.R)
    private val generationSupported = sdkInt >= Build.VERSION_CODES.R

    private val keyColumn = if (generationSupported) MediaColumns.GENERATION_ADDED else MediaColumns.DATE_ADDED

    override fun currentBaseline(): MediaBaseline = if (generationSupported) {
        currentGenerationBaseline()
    } else {
        val newest = query(selection = null, args = emptyList(), order = ORDER_DESC, limit = 1).firstOrNull()
        MediaBaseline.DateAdded(key = newest?.key ?: 0L, lastId = newest?.photo?.id ?: 0L)
    }

    override fun addedSince(baseline: MediaBaseline): NewPhotoScan {
        if (generationSupported) {
            // MediaStore가 재색인되면 generation이 처음부터 다시 매겨진다 → 기준점을 다시 잡고 그 사이 항목은 건너뛴다.
            // API 29에서 30+로 OS가 올라간 경우도 같다.
            val current = MediaStore.getVersion(appContext, MediaStore.VOLUME_EXTERNAL)
            if (baseline !is MediaBaseline.Generation || baseline.version != current) {
                return NewPhotoScan(emptyList(), currentGenerationBaseline(), baselineReset = true)
            }
        }
        val rows = query(
            selection = "($keyColumn > ?) OR ($keyColumn = ? AND ${MediaColumns._ID} > ?)",
            args = listOf(baseline.key.toString(), baseline.key.toString(), baseline.lastId.toString()),
            order = ORDER_ASC,
            limit = null
        )
        val beforePending = rows.takeWhile { !it.pending }.lastOrNull()
        val next = if (beforePending ==
            null
        ) {
            baseline
        } else {
            baseline.advancedTo(beforePending.key, beforePending.photo.id)
        }
        return NewPhotoScan(photos = rows.filterNot { it.pending }.map { it.photo }, next = next)
    }

    override fun find(mediaId: Long): PhotoItem? {
        val cursor =
            resolver.query(collection, PROJECTION + keyColumn, "${MediaColumns._ID} = ?", arrayOf("$mediaId"), null)
                ?: throw IllegalStateException("MediaStore query returned null")
        return cursor.use { readRows(it) }.firstOrNull { !it.pending }?.photo
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun currentGenerationBaseline() = MediaBaseline.Generation(
        version = MediaStore.getVersion(appContext, MediaStore.VOLUME_EXTERNAL),
        key = MediaStore.getGeneration(appContext, MediaStore.VOLUME_EXTERNAL),
        lastId = Long.MAX_VALUE
    )

    private fun MediaBaseline.advancedTo(key: Long, lastId: Long): MediaBaseline = when (this) {
        is MediaBaseline.Generation -> copy(key = key, lastId = lastId)
        is MediaBaseline.DateAdded -> copy(key = key, lastId = lastId)
    }

    private class Row(val photo: PhotoItem, val key: Long, val pending: Boolean)

    private fun query(selection: String?, args: List<String>, order: String, limit: Int?): List<Row> {
        val queryArgs = Bundle().apply {
            if (selection != null) {
                putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection)
                putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, args.toTypedArray())
            }
            putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, "$keyColumn $order, ${MediaColumns._ID} $order")
            if (limit != null) putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
            if (generationSupported) putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_INCLUDE)
        }
        val uri = if (generationSupported) collection else includePendingApi29()
        val cursor = resolver.query(uri, PROJECTION + keyColumn, queryArgs, null)
            ?: throw IllegalStateException("MediaStore query returned null")
        return cursor.use { readRows(it) }
    }

    @Suppress("DEPRECATION") // API 29에서는 QUERY_ARG_MATCH_PENDING이 없다.
    private fun includePendingApi29() = MediaStore.setIncludePending(collection)

    private fun readRows(cursor: Cursor): List<Row> {
        val id = cursor.getColumnIndexOrThrow(MediaColumns._ID)
        val name = cursor.getColumnIndexOrThrow(MediaColumns.DISPLAY_NAME)
        val mime = cursor.getColumnIndexOrThrow(MediaColumns.MIME_TYPE)
        val taken = cursor.getColumnIndexOrThrow(MediaColumns.DATE_TAKEN)
        val pending = cursor.getColumnIndexOrThrow(MediaColumns.IS_PENDING)
        val key = cursor.getColumnIndexOrThrow(keyColumn)
        return buildList {
            while (cursor.moveToNext()) {
                val photoId = cursor.getLong(id)
                val photo = PhotoItem(
                    id = photoId,
                    uri = ContentUris.withAppendedId(collection, photoId),
                    displayName = cursor.getString(name),
                    mimeType = cursor.getString(mime),
                    dateTakenMillis = if (cursor.isNull(taken)) null else cursor.getLong(taken)
                )
                add(Row(photo, cursor.getLong(key), cursor.getInt(pending) != 0))
            }
        }
    }

    private companion object {
        val PROJECTION = arrayOf(
            MediaColumns._ID,
            MediaColumns.DISPLAY_NAME,
            MediaColumns.MIME_TYPE,
            MediaColumns.DATE_TAKEN,
            MediaColumns.IS_PENDING
        )
    }
}
