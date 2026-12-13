package app.picgather.provider.gdrive

import app.picgather.core.model.Asset
import app.picgather.core.model.DriveRelayFile
import app.picgather.core.model.value
import java.io.InputStream
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

private const val FOLDER_MIME_TYPE = "application/vnd.google-apps.folder"
private val JSON_MEDIA_TYPE = "application/json; charset=UTF-8".toMediaType()

/**
 * Android 원본 사진을 사용자 Google Drive 중계 폴더(contracts drive-relay-file)에 올린다 (AC-6).
 * ① 휴지통이 아닌 중계 폴더를 찾고 없으면 만든다 ② 폴더에 같은 sha256 파일이 있으면 올리지 않는다
 * ③ 없으면 재개 가능 업로드로 계약 이름·appProperties와 함께 올린다.
 * 네트워크 호출은 블로킹이므로 작업 스레드에서 부른다.
 */
class DriveRelayUploader(
    private val client: OkHttpClient,
    private val tokens: AccessTokenSource,
    private val baseUrl: HttpUrl = DriveEndpoints.BASE_URL,
    private val sleeper: Sleeper = Sleeper(Thread::sleep)
) {
    /** [content]는 호출마다 원본을 처음부터 읽는 새 스트림을 돌려줘야 한다 (재개 시 다시 연다). */
    fun upload(
        asset: Asset,
        onProgress: (Long, Long) -> Unit = { _, _ -> },
        content: () -> InputStream
    ): RelayUploadResult {
        val relay = DriveRelayFile.from(asset)
        val caller = DriveCaller(client, tokens, sleeper)
        return try {
            val folderId = findFolder(caller) ?: createFolder(caller)
            val existing = findDuplicate(caller, folderId, asset.sha256)
            if (existing != null) {
                RelayUploadResult.AlreadyUploaded(existing)
            } else {
                val sessionUrl = startSession(caller, relay, folderId, asset.byteSize)
                RelayUploadResult.Uploaded(sendContent(caller, sessionUrl, relay, asset.byteSize, onProgress, content))
            }
        } catch (e: DriveCallFailed) {
            RelayUploadResult.Failed(e.failure)
        } catch (e: UnexpectedResponseException) {
            RelayUploadResult.Failed(UploadFailure.UnexpectedResponse(e.message.orEmpty()))
        }
    }

    private fun filesUrl(): HttpUrl.Builder = baseUrl.newBuilder().addPathSegments(DriveEndpoints.FILES_PATH)

    private fun findFolder(caller: DriveCaller): String? {
        val q = "name = ${quote(
            DriveRelayFile.FOLDER_NAME
        )} and mimeType = ${quote(FOLDER_MIME_TYPE)} and trashed = false"
        return caller.call { token -> search(q, token, orderBy = "createdTime") }.firstFileId()
    }

    private fun createFolder(caller: DriveCaller): String {
        val body = JsonObject(
            mapOf("name" to JsonPrimitive(DriveRelayFile.FOLDER_NAME), "mimeType" to JsonPrimitive(FOLDER_MIME_TYPE))
        )
        return caller.call { token ->
            authorized(token)
                .url(filesUrl().addQueryParameter("fields", "id").build())
                .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
        }.requireId()
    }

    private fun findDuplicate(caller: DriveCaller, folderId: String, sha256: String): String? {
        val q = "${quote(folderId)} in parents and appProperties has { key='sha256' and value=${quote(sha256)} } " +
            "and trashed = false"
        return caller.call { token -> search(q, token, orderBy = null) }.firstFileId()
    }

    private fun search(q: String, token: String, orderBy: String?): Request {
        val url = filesUrl()
            .addQueryParameter("q", q)
            .addQueryParameter("spaces", "drive")
            .addQueryParameter("fields", "files(id)")
            .addQueryParameter("pageSize", "1")
        orderBy?.let { url.addQueryParameter("orderBy", it) }
        return authorized(token).url(url.build()).get().build()
    }

    private fun startSession(caller: DriveCaller, relay: DriveRelayFile, folderId: String, byteSize: Long): HttpUrl {
        val metadata = JsonObject(
            mapOf(
                "name" to JsonPrimitive(relay.name),
                "mimeType" to JsonPrimitive(relay.mimeType.value),
                "parents" to JsonArray(listOf(JsonPrimitive(folderId))),
                "appProperties" to JsonObject(relay.appProperties.mapValues { JsonPrimitive(it.value) })
            )
        )
        val reply = caller.call { token ->
            authorized(token)
                .url(
                    baseUrl.newBuilder().addPathSegments(DriveEndpoints.UPLOAD_PATH)
                        .addQueryParameter("uploadType", "resumable")
                        .addQueryParameter("fields", "id")
                        .build()
                )
                .header("X-Upload-Content-Type", relay.mimeType.value)
                .header("X-Upload-Content-Length", byteSize.toString())
                .post(metadata.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
        }
        val location = reply.headers["Location"] ?: throw UnexpectedResponseException("missing upload session Location")
        return baseUrl.resolve(location) ?: throw UnexpectedResponseException("invalid upload session Location")
    }

    /** 원본을 세션 URI로 보낸다. 재시도 때는 서버가 받은 위치를 물어 그다음 바이트부터 보낸다 (resumable). */
    private fun sendContent(
        caller: DriveCaller,
        sessionUrl: HttpUrl,
        relay: DriveRelayFile,
        byteSize: Long,
        onProgress: (Long, Long) -> Unit,
        content: () -> InputStream
    ): String = caller.retrying { attempt ->
        val status = if (attempt == 0) null else caller.send { token -> statusRequest(token, sessionUrl, byteSize) }
        if (status != null && !status.isResumeIncomplete) {
            status
        } else {
            val offset = status?.let(::nextOffset) ?: 0L
            caller.send { token ->
                val body = ContentRequestBody(relay.mimeType.value.toMediaType(), byteSize, offset, content, onProgress)
                authorized(token).url(sessionUrl).apply {
                    if (offset > 0) header("Content-Range", "bytes $offset-${byteSize - 1}/$byteSize")
                }.put(body).build()
            }
        }
    }.requireId()

    private fun statusRequest(token: String, sessionUrl: HttpUrl, byteSize: Long): Request = authorized(token)
        .url(sessionUrl)
        .header("Content-Range", "bytes */$byteSize")
        .put(ByteArray(0).toRequestBody())
        .build()

    /** 308 응답의 `Range: bytes=0-N` → 다음 보낼 위치 N+1. 헤더가 없으면 받은 바이트가 없다. */
    private fun nextOffset(status: HttpReply): Long {
        val range = status.headers["Range"] ?: return 0L
        val end = range.substringAfterLast('-').toLongOrNull()
            ?: throw UnexpectedResponseException("invalid Range header: $range")
        return end + 1
    }

    private fun authorized(token: String): Request.Builder = Request.Builder().header("Authorization", "Bearer $token")
}

/** Drive REST 엔드포인트 (하드코딩 금지 원칙에 따라 한 곳에 둔다). */
object DriveEndpoints {
    val BASE_URL: HttpUrl = HttpUrl.Builder().scheme("https").host("www.googleapis.com").build()
    const val FILES_PATH = "drive/v3/files"
    const val UPLOAD_PATH = "upload/drive/v3/files"
}
