package app.picgather.ui

import app.picgather.photos.PhotoItem

/** 화면 동작 모음 (Composable 매개변수를 줄이기 위해 묶는다). */
data class UploadActions(
    val onSignIn: () -> Unit,
    val onRequestPhotos: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onUpload: (PhotoItem) -> Unit
)
