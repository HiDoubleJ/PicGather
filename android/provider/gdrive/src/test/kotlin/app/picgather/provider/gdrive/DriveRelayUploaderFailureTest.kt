package app.picgather.provider.gdrive

import java.io.IOException
import java.io.InputStream
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** AC-7: 진행률, 결과 구분, 401 재인가, 지수 백오프 재시도, 용량 부족·네트워크 오류, 재개. */
class DriveRelayUploaderFailureTest {
    private val server = MockWebServer()
    private val tokens = FakeTokens()
    private val sleeper = RecordingSleeper()
    private val asset = relayFixture().toAsset()
    private val content = ByteArray(asset.byteSize.toInt()) { (it * 7 % 256).toByte() }

    private fun uploader(tokenSource: AccessTokenSource = tokens, url: okhttp3.HttpUrl = server.url("/")) =
        DriveRelayUploader(OkHttpClient(), tokenSource, url, sleeper)

    private fun upload(
        progress: (Long, Long) -> Unit = { _, _ -> },
        source: () -> InputStream = { content.inputStream() }
    ) = uploader().upload(asset, progress, source)

    private fun enqueueFolderAndNoDuplicate() {
        server.enqueue(json(200, """{"files":[{"id":"folder1"}]}"""))
        server.enqueue(json(200, """{"files":[]}"""))
    }

    private fun enqueueSession() = server.enqueue(session(server.url("/upload/session/s1").toString()))

    @Before
    fun setUp() {
        server.start()
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun progressIsReportedUntilAllBytesAreSent() {
        enqueueFolderAndNoDuplicate()
        enqueueSession()
        server.enqueue(json(200, """{"id":"file1"}"""))
        val events = mutableListOf<Pair<Long, Long>>()

        assertEquals(RelayUploadResult.Uploaded("file1"), upload(progress = { sent, total -> events += sent to total }))

        assertTrue(events.size > 1)
        assertTrue(events.zipWithNext().all { (a, b) -> b.first > a.first })
        assertEquals(content.size.toLong() to content.size.toLong(), events.last())
    }

    @Test
    fun unauthorizedIsRetriedOnceWithFreshToken() {
        server.enqueue(driveError(401, "authError"))
        enqueueFolderAndNoDuplicate()
        enqueueSession()
        server.enqueue(json(200, """{"id":"file1"}"""))

        assertEquals(RelayUploadResult.Uploaded("file1"), upload())

        assertEquals(listOf("token-1"), tokens.rejected)
        assertEquals("Bearer token-1", server.takeRequest().headers["Authorization"])
        assertEquals("Bearer token-2", server.takeRequest().headers["Authorization"])
    }

    @Test
    fun unauthorizedAfterReauthorizationFails() {
        server.enqueue(driveError(401, "authError"))
        server.enqueue(driveError(401, "authError"))

        assertEquals(RelayUploadResult.Failed(UploadFailure.Unauthorized), upload())
        assertEquals(1, tokens.rejected.size)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun unavailableTokenFailsWithoutRequests() {
        val noToken = FakeTokens(failWith = DriveAuthorizationException("consent required"))

        assertEquals(
            RelayUploadResult.Failed(UploadFailure.Unauthorized),
            uploader(tokenSource = noToken).upload(asset) { content.inputStream() }
        )
        assertEquals(0, server.requestCount)
    }

    @Test
    fun rateLimitAndServerErrorsAreRetriedWithExponentialBackoff() {
        server.enqueue(json(429, "{}"))
        server.enqueue(driveError(403, "userRateLimitExceeded"))
        server.enqueue(json(503, "{}"))
        enqueueFolderAndNoDuplicate()
        enqueueSession()
        server.enqueue(json(200, """{"id":"file1"}"""))

        assertEquals(RelayUploadResult.Uploaded("file1"), upload())
        assertEquals(listOf(1_000L, 2_000L, 4_000L), sleeper.sleeps)
    }

    @Test
    fun retriesStopAfterThreeAttempts() {
        repeat(4) { server.enqueue(json(500, "{}")) }
        server.enqueue(json(200, """{"files":[]}"""))

        assertEquals(RelayUploadResult.Failed(UploadFailure.RetriesExhausted(500)), upload())
        assertEquals(4, server.requestCount)
        assertEquals(3, sleeper.sleeps.size)
    }

    @Test
    fun rateLimitExhaustionIsReported() {
        repeat(4) { server.enqueue(driveError(403, "rateLimitExceeded")) }

        assertEquals(RelayUploadResult.Failed(UploadFailure.RetriesExhausted(403)), upload())
    }

    @Test
    fun storageQuotaExceededIsNotRetried() {
        enqueueFolderAndNoDuplicate()
        server.enqueue(driveError(403, "storageQuotaExceeded"))

        assertEquals(RelayUploadResult.Failed(UploadFailure.StorageQuotaExceeded), upload())
        assertEquals(3, server.requestCount)
        assertTrue(sleeper.sleeps.isEmpty())
    }

    @Test
    fun otherForbiddenIsNotRetried() {
        server.enqueue(driveError(403, "insufficientFilePermissions"))

        assertEquals(RelayUploadResult.Failed(UploadFailure.Http(403, "insufficientFilePermissions")), upload())
        assertTrue(sleeper.sleeps.isEmpty())
    }

    @Test
    fun networkErrorIsReported() {
        val closedUrl = server.url("/")
        server.close()

        val result = uploader(url = closedUrl).upload(asset) { content.inputStream() }

        assertTrue(result.toString(), (result as RelayUploadResult.Failed).failure is UploadFailure.Network)
    }

    @Test
    fun unreadableSourceIsNotReportedAsNetworkError() {
        enqueueFolderAndNoDuplicate()
        enqueueSession()
        server.enqueue(json(200, """{"id":"never"}"""))

        val result = upload(source = { throw IOException("revoked") })

        assertTrue(result.toString(), (result as RelayUploadResult.Failed).failure is UploadFailure.SourceUnreadable)
    }

    @Test
    fun interruptedUploadResumesFromServerOffset() {
        val received = 100_000
        enqueueFolderAndNoDuplicate()
        enqueueSession()
        server.enqueue(json(503, "{}"))
        server.enqueue(MockResponse.Builder().code(308).setHeader("Range", "bytes=0-${received - 1}").build())
        server.enqueue(json(200, """{"id":"file1"}"""))

        assertEquals(RelayUploadResult.Uploaded("file1"), upload())

        repeat(3) { server.takeRequest() }
        val failedPut = server.takeRequest()
        assertEquals("PUT", failedPut.method)
        val status = server.takeRequest()
        assertEquals("PUT", status.method)
        assertEquals("bytes */${content.size}", status.headers["Content-Range"])
        assertEquals(0L, status.bodySize)
        val resumed = server.takeRequest()
        assertEquals("bytes $received-${content.size - 1}/${content.size}", resumed.headers["Content-Range"])
        assertArrayEquals(content.copyOfRange(received, content.size), requireNotNull(resumed.body).toByteArray())
        assertEquals(listOf(1_000L), sleeper.sleeps)
    }
}
