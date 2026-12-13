package app.picgather.ui

import android.graphics.Bitmap
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import app.picgather.R
import app.picgather.core.designsystem.PgTheme
import app.picgather.photos.PhotoAccess
import app.picgather.photos.PhotoItem
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 사진 권한 상태 안내와 최신순 사진 목록 (AC-9, AC-10). */
@Composable
internal fun PhotoSection(
    access: PhotoAccess,
    photos: List<PhotoItem>,
    loadFailed: Boolean,
    onRequestPhotos: () -> Unit,
    onOpenSettings: () -> Unit,
    onPick: (PhotoItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(PgTheme.spacing.sm)) {
        PhotoAccessNotice(access = access, onRequestPhotos = onRequestPhotos, onOpenSettings = onOpenSettings)
        if (access is PhotoAccess.Granted) {
            if (loadFailed) ErrorText(stringResource(R.string.photo_list_failed))
            PhotoList(photos = photos, onPick = onPick)
        }
    }
}

@Composable
private fun PhotoAccessNotice(access: PhotoAccess, onRequestPhotos: () -> Unit, onOpenSettings: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PgTheme.spacing.sm)) {
        when (access) {
            PhotoAccess.NotRequested -> Button(onClick = onRequestPhotos) { Text(stringResource(R.string.pick_photo)) }

            is PhotoAccess.Denied -> {
                ErrorText(stringResource(R.string.photo_permission_denied))
                if (access.canAskAgain) {
                    Button(onClick = onRequestPhotos) { Text(stringResource(R.string.request_again)) }
                } else {
                    Button(onClick = onOpenSettings) { Text(stringResource(R.string.open_settings)) }
                }
            }

            is PhotoAccess.Granted -> {
                if (access.partial) {
                    Text(stringResource(R.string.photo_partial_access))
                    OutlinedButton(onClick = onRequestPhotos) { Text(stringResource(R.string.select_more)) }
                }
                if (!access.location) {
                    ErrorText(stringResource(R.string.photo_location_missing))
                    Row(horizontalArrangement = Arrangement.spacedBy(PgTheme.spacing.sm)) {
                        OutlinedButton(onClick = onRequestPhotos) { Text(stringResource(R.string.request_again)) }
                        OutlinedButton(onClick = onOpenSettings) { Text(stringResource(R.string.open_settings)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoList(photos: List<PhotoItem>, onPick: (PhotoItem) -> Unit) {
    if (photos.isEmpty()) {
        Text(stringResource(R.string.photo_list_empty))
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(PgTheme.spacing.sm)) {
        items(photos, key = { it.id }) { photo ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onPick(photo) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PgTheme.spacing.md)
            ) {
                Thumbnail(photo = photo, size = PgTheme.spacing.xl * 2)
                Text(photo.displayName ?: photo.id.toString())
            }
        }
    }
}

/** MediaStore 썸네일 (API 29+ `loadThumbnail`, 새 이미지 라이브러리 없이). 실패하면 "미리보기 없음"을 보인다. */
@Composable
private fun Thumbnail(photo: PhotoItem, size: Dp) {
    val resolver = LocalContext.current.contentResolver
    val px = with(LocalDensity.current) { size.roundToPx() }
    val bitmap: Bitmap? by produceState<Bitmap?>(initialValue = null, photo.uri, px) {
        value = withContext(Dispatchers.IO) {
            try {
                resolver.loadThumbnail(photo.uri, Size(px, px), null)
            } catch (_: IOException) {
                null // 썸네일만 실패. 목록 항목과 이름은 그대로 보이고 "미리보기 없음"을 표시한다.
            }
        }
    }
    val image = bitmap
    if (image != null) {
        Image(bitmap = image.asImageBitmap(), contentDescription = photo.displayName, modifier = Modifier.size(size))
    } else {
        Text(stringResource(R.string.no_preview), modifier = Modifier.size(size))
    }
}
