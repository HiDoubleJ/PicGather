package app.picgather.core.model

import app.picgather.core.testing.ContractFixtures
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceContractTest {
    private val fixtures = ContractFixtures.load("device")

    @Test
    fun fixturesExist() {
        assertTrue("device fixtures must exist", fixtures.isNotEmpty())
    }

    @Test
    fun everyFixtureRoundTrips() {
        fixtures.forEach { (name, raw) ->
            val device = ContractJson.decodeFromString(Device.serializer(), raw)
            val reEncoded = ContractJson.encodeToString(Device.serializer(), device)
            assertEquals(
                name,
                Json.parseToJsonElement(raw),
                Json.parseToJsonElement(reEncoded) as JsonElement
            )
        }
    }

    @Test(expected = SerializationException::class)
    fun unknownFieldIsRejected() {
        val raw = fixtures.first().second.trimEnd().removeSuffix("}") + ""","extra":true}"""
        ContractJson.decodeFromString(Device.serializer(), raw)
    }
}
