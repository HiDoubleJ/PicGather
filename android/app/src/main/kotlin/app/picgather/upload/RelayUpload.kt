package app.picgather.upload

import app.picgather.core.model.Asset
import app.picgather.provider.gdrive.RelayUploadResult
import java.io.InputStream

/** Drive 중계 업로드 경계 (운영: DriveRelayUploader::upload). 블로킹 호출이라 IO 디스패처에서 부른다. */
fun interface RelayUpload {
    fun upload(asset: Asset, onProgress: (Long, Long) -> Unit, content: () -> InputStream): RelayUploadResult
}
