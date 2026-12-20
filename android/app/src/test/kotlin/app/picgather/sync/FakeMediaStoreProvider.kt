package app.picgather.sync

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore

/** 테스트용 MediaStore. 조회 조건을 기록하고, 실제 DB가 조건으로 걸러 낸 결과라고 보고 [rows]를 돌려준다. */
class FakeMediaStoreProvider : ContentProvider() {
    data class Row(
        val id: Long,
        val name: String,
        val mime: String,
        val generation: Long,
        val dateAdded: Long,
        val pending: Boolean = false,
        val taken: Long? = 1_000L
    )

    var version = "v1"
    var generation = 0L
    var rows: List<Row> = emptyList()
    val queries = mutableListOf<Query>()

    data class Query(
        val uri: Uri,
        val projection: List<String>,
        val selection: String?,
        val args: List<String>,
        val sort: String?
    )

    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle = when (method) {
        "get_version" -> Bundle().apply { putString(Intent.EXTRA_TEXT, version) }
        "get_generation" -> Bundle().apply { putLong(Intent.EXTRA_INDEX, generation) }
        else -> error("unexpected call $method")
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        args: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val columns = requireNotNull(projection)
        queries += Query(uri, columns.toList(), selection, args?.toList().orEmpty(), sortOrder)
        return MatrixCursor(columns).apply { rows.forEach { addRow(columns.map { c -> value(it, c) }.toTypedArray()) } }
    }

    private fun value(row: Row, column: String): Any? = when (column) {
        MediaStore.MediaColumns._ID -> row.id
        MediaStore.MediaColumns.DISPLAY_NAME -> row.name
        MediaStore.MediaColumns.MIME_TYPE -> row.mime
        MediaStore.MediaColumns.GENERATION_ADDED -> row.generation
        MediaStore.MediaColumns.DATE_ADDED -> row.dateAdded
        MediaStore.MediaColumns.IS_PENDING -> if (row.pending) 1 else 0
        MediaStore.MediaColumns.DATE_TAKEN -> row.taken
        else -> null
    }

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
}
