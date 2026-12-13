package app.picgather.core.model

import app.picgather.core.testing.ContractFixtures
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** contracts/fixtures/drive-relay-file/ fixture 왕복 테스트와 Asset ↔ appProperties 변환 테스트 (AC-4). */
class DriveRelayFileContractTest {
    private val fixtures = ContractFixtures.load("drive-relay-file")

    private fun decode(raw: String): DriveRelayFile = ContractJson.decodeFromString(DriveRelayFile.serializer(), raw)

    private fun firstFixture(): JsonObject = Json.parseToJsonElement(fixtures.first().second).jsonObject

    private fun validWith(field: String, value: JsonElement): String =
        JsonObject(firstFixture() + (field to value)).toString()

    private fun validWithProperties(transform: (MutableMap<String, JsonElement>) -> Unit): String {
        val props = firstFixture().getValue("appProperties").jsonObject.toMutableMap().also(transform)
        return validWith("appProperties", JsonObject(props))
    }

    private val asset =
        Asset(
            schemaVersion = Asset.SCHEMA_VERSION,
            sha256 = "0b6f5b9ad7c1a4e1f2d3c4b5a69788796a5b4c3d2e1f00112233445566778899",
            sourceDeviceId = "dev_android_0001",
            mediaType = MediaType.IMAGE,
            mimeType = MimeType.IMAGE_JPEG,
            byteSize = 2_483_011,
            capturedAt = "2026-11-18T23:41:07Z"
        )

    @Test
    fun fixturesExist() {
        assertTrue("drive-relay-file fixtures must exist", fixtures.isNotEmpty())
    }

    @Test
    fun everyFixtureRoundTrips() {
        fixtures.forEach { (name, raw) ->
            val reEncoded = ContractJson.encodeToString(DriveRelayFile.serializer(), decode(raw))
            assertEquals(name, Json.parseToJsonElement(raw), Json.parseToJsonElement(reEncoded))
        }
    }

    @Test
    fun everyFixtureRoundTripsThroughAsset() {
        fixtures.forEach { (name, raw) ->
            val relay = decode(raw)
            assertEquals(name, relay, DriveRelayFile.from(relay.toAsset()))
        }
    }

    @Test
    fun assetBecomesContractNameFolderAndAppProperties() {
        val relay = DriveRelayFile.from(asset)

        assertEquals("PicGather", relay.folderName)
        assertEquals("${asset.sha256}.jpg", relay.name)
        assertEquals(MimeType.IMAGE_JPEG, relay.mimeType)
        assertEquals(
            mapOf(
                "schemaVersion" to "1",
                "sha256" to asset.sha256,
                "sourceDeviceId" to "dev_android_0001",
                "mediaType" to "image",
                "mimeType" to "image/jpeg",
                "byteSize" to "2483011",
                "capturedAt" to "2026-11-18T23:41:07Z"
            ),
            relay.appProperties
        )
        assertEquals(asset, relay.toAsset())
    }

    @Test
    fun everyMimeTypeHasContractExtension() {
        val expected =
            mapOf(
                MimeType.IMAGE_JPEG to "jpg",
                MimeType.IMAGE_HEIC to "heic",
                MimeType.IMAGE_PNG to "png",
                MimeType.IMAGE_WEBP to "webp",
                MimeType.VIDEO_MP4 to "mp4",
                MimeType.VIDEO_QUICKTIME to "mov"
            )
        MimeType.entries.forEach { mime ->
            val media = if (mime.name.startsWith("VIDEO")) MediaType.VIDEO else MediaType.IMAGE
            val relay = DriveRelayFile.from(asset.copy(mimeType = mime, mediaType = media))
            assertEquals("${asset.sha256}.${expected.getValue(mime)}", relay.name)
        }
    }

    @Test
    fun everyAppPropertyFitsDriveByteLimit() {
        val longest = asset.copy(sourceDeviceId = "d".repeat(64), capturedAt = "2026-11-18T23:41:07.123456789+09:00")
        DriveRelayFile.from(longest).appProperties.forEach { (key, value) ->
            assertTrue(key, (key + value).toByteArray(Charsets.UTF_8).size <= 124)
        }
    }

    @Test
    fun invalidRelayFilesAreRejected() {
        val sha = "0b6f5b9ad7c1a4e1f2d3c4b5a69788796a5b4c3d2e1f00112233445566778899"
        listOf(
            "folderName" to validWith("folderName", JsonPrimitive("Photos")),
            "name sha mismatch" to validWith("name", JsonPrimitive("${"a".repeat(64)}.jpg")),
            "name extension mismatch" to validWith("name", JsonPrimitive("$sha.png")),
            "mimeType mismatch" to validWith("mimeType", JsonPrimitive("image/png")),
            "missing key" to validWithProperties { it.remove("capturedAt") },
            "unknown key" to validWithProperties { it["latitude"] = JsonPrimitive("37.5") },
            "schemaVersion" to validWithProperties { it["schemaVersion"] = JsonPrimitive("2") },
            "byteSize not numeric" to validWithProperties { it["byteSize"] = JsonPrimitive("12a") },
            "byteSize zero" to validWithProperties { it["byteSize"] = JsonPrimitive("0") },
            "mediaType" to validWithProperties { it["mediaType"] = JsonPrimitive("audio") },
            "capturedAt" to validWithProperties { it["capturedAt"] = JsonPrimitive("2026-11-18") }
        ).forEach { (case, raw) ->
            assertThrows(case, IllegalArgumentException::class.java) { decode(raw) }
        }
    }
}
