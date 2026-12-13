package app.picgather.provider.gdrive

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** AC-6: 중계 폴더 찾기·만들기, sha256 중복 확인, 재개 가능 업로드 요청 형식. */
class DriveRelayUploaderTest {
    private val server = MockWebServer()
    private val tokens = FakeTokens()
    private val relay = relayFixture()
    private val asset = relay.toAsset()
    private val content = ByteArray(asset.byteSize.toInt()) { (it * 31 % 256).toByte() }

    private fun uploader() = DriveRelayUploader(
        client = OkHttpClient(),
        tokens = tokens,
        baseUrl = server.url("/"),
        sleeper = RecordingSleeper()
    )

    private fun upload() = uploader().upload(asset) { content.inputStream() }

    @Before
    fun setUp() {
        server.start()
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun createsFolderWhenMissingAndUploadsOriginalBytesWithContractMetadata() {
        server.enqueue(json(200, """{"files":[]}"""))
        server.enqueue(json(200, """{"id":"folder1"}"""))
        server.enqueue(json(200, """{"files":[]}"""))
        server.enqueue(session(server.url("/upload/session/abc").toString()))
        server.enqueue(json(200, """{"id":"file1"}"""))

        assertEquals(RelayUploadResult.Uploaded("file1"), upload())

        val findFolder = server.takeRequest()
        assertEquals("GET", findFolder.method)
        assertEquals("/drive/v3/files", findFolder.url.encodedPath)
        assertEquals(
            "name = 'PicGather' and mimeType = 'application/vnd.google-apps.folder' and trashed = false",
            findFolder.url.queryParameter("q")
        )
        assertEquals("Bearer token-1", findFolder.headers["Authorization"])

        val createFolder = server.takeRequest()
        assertEquals("POST", createFolder.method)
        assertEquals("/drive/v3/files", createFolder.url.encodedPath)
        assertEquals(
            JsonObject(
                mapOf(
                    "name" to JsonPrimitive("PicGather"),
                    "mimeType" to JsonPrimitive("application/vnd.google-apps.folder")
                )
            ),
            createFolder.bodyJson()
        )

        val findDuplicate = server.takeRequest()
        assertEquals("GET", findDuplicate.method)
        assertEquals(
            "'folder1' in parents and appProperties has { key='sha256' and value='${asset.sha256}' } " +
                "and trashed = false",
            findDuplicate.url.queryParameter("q")
        )

        val start = server.takeRequest()
        assertEquals("POST", start.method)
        assertEquals("/upload/drive/v3/files", start.url.encodedPath)
        assertEquals("resumable", start.url.queryParameter("uploadType"))
        assertEquals("image/jpeg", start.headers["X-Upload-Content-Type"])
        assertEquals(content.size.toString(), start.headers["X-Upload-Content-Length"])
        assertEquals("Bearer token-1", start.headers["Authorization"])
        val metadata = start.bodyJson()
        assertEquals(JsonPrimitive(relay.name), metadata["name"])
        assertEquals(JsonPrimitive("image/jpeg"), metadata["mimeType"])
        assertEquals(JsonArray(listOf(JsonPrimitive("folder1"))), metadata["parents"])
        assertEquals(JsonObject(relay.appProperties.mapValues { JsonPrimitive(it.value) }), metadata["appProperties"])

        val data = server.takeRequest()
        assertEquals("PUT", data.method)
        assertEquals("/upload/session/abc", data.url.encodedPath)
        assertEquals("image/jpeg", data.headers["Content-Type"])
        assertArrayEquals(content, requireNotNull(data.body).toByteArray())
    }

    @Test
    fun existingFolderIsReused() {
        server.enqueue(json(200, """{"files":[{"id":"folder9"}]}"""))
        server.enqueue(json(200, """{"files":[]}"""))
        server.enqueue(session(server.url("/upload/session/def").toString()))
        server.enqueue(json(201, """{"id":"file2"}"""))

        assertEquals(RelayUploadResult.Uploaded("file2"), upload())

        server.takeRequest()
        val findDuplicate = server.takeRequest()
        assertEquals("GET", findDuplicate.method)
        assert(findDuplicate.url.queryParameter("q").orEmpty().startsWith("'folder9' in parents"))
        assertEquals(4, server.requestCount)
    }

    @Test
    fun sameHashInFolderIsNotUploadedAgain() {
        server.enqueue(json(200, """{"files":[{"id":"folder9"}]}"""))
        server.enqueue(json(200, """{"files":[{"id":"file7"}]}"""))

        assertEquals(RelayUploadResult.AlreadyUploaded("file7"), upload())
        assertEquals(2, server.requestCount)
    }
}
