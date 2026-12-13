package app.picgather.core.model

import app.picgather.core.testing.ContractFixtures
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AssetContractTest {
    private val fixtures = ContractFixtures.load("asset")

    private fun validWith(field: String, value: JsonElement): String {
        val valid = Json.parseToJsonElement(fixtures.first().second).jsonObject
        return JsonObject(valid + (field to value)).toString()
    }

    private fun decode(raw: String): Asset = ContractJson.decodeFromString(Asset.serializer(), raw)

    private fun assertRejectedByModel(field: String, value: JsonElement) {
        val e = assertThrows("$field=$value", IllegalArgumentException::class.java) {
            decode(validWith(field, value))
        }
        assertFalse("$field=$value must fail model validation, not decoding", e is SerializationException)
    }

    private fun assertRejectedByDecoding(field: String, value: JsonElement) {
        assertThrows("$field=$value", SerializationException::class.java) { decode(validWith(field, value)) }
    }

    @Test
    fun fixturesExist() {
        assertTrue("asset fixtures must exist", fixtures.isNotEmpty())
    }

    @Test
    fun everyFixtureRoundTrips() {
        fixtures.forEach { (name, raw) ->
            val reEncoded = ContractJson.encodeToString(Asset.serializer(), decode(raw))
            assertEquals(name, Json.parseToJsonElement(raw), Json.parseToJsonElement(reEncoded))
        }
    }

    @Test
    fun unknownFieldIsRejected() {
        assertRejectedByDecoding("extra", JsonPrimitive(true))
    }

    @Test
    fun valuesOutsideEnumsAreRejected() {
        assertRejectedByDecoding("mediaType", JsonPrimitive("audio"))
        assertRejectedByDecoding("mimeType", JsonPrimitive("image/gif"))
    }

    @Test
    fun unsupportedSchemaVersionIsRejected() {
        // v1은 받지 않는다 (refined-prd OOS-12)
        assertRejectedByModel("schemaVersion", JsonPrimitive(1))
        assertRejectedByModel("schemaVersion", JsonPrimitive(3))
    }

    @Test
    fun webpMimeTypeIsAccepted() {
        assertEquals(MimeType.IMAGE_WEBP, decode(validWith("mimeType", JsonPrimitive("image/webp"))).mimeType)
    }

    @Test
    fun malformedSha256IsRejected() {
        assertRejectedByModel("sha256", JsonPrimitive("A".repeat(64)))
        assertRejectedByModel("sha256", JsonPrimitive("a".repeat(63)))
    }

    @Test
    fun malformedSourceDeviceIdIsRejected() {
        assertRejectedByModel("sourceDeviceId", JsonPrimitive("dev_01"))
        assertRejectedByModel("sourceDeviceId", JsonPrimitive("dev android 01"))
    }

    @Test
    fun byteSizeBelowOneIsRejected() {
        assertRejectedByModel("byteSize", JsonPrimitive(0))
    }

    @Test
    fun nonRfc3339CapturedAtIsRejected() {
        listOf(
            "2026-11-18T23:41:07",
            "2026-11-18",
            "2026-11-18 23:41:07Z",
            "2026-02-30T10:00:00Z",
            "2026-11-18T24:00:00Z",
            "2026-11-18T10:00:00+24:00"
        ).forEach { assertRejectedByModel("capturedAt", JsonPrimitive(it)) }
    }

    @Test
    fun rfc3339CapturedAtVariantsAreAccepted() {
        listOf(
            "2026-11-18T23:41:07.123456-05:30",
            "2026-11-18t23:41:07z",
            "2028-02-29T00:00:00Z"
        ).forEach { assertEquals(it, decode(validWith("capturedAt", JsonPrimitive(it))).capturedAt) }
    }
}
