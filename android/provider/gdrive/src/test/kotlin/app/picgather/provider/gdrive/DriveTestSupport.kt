package app.picgather.provider.gdrive

import app.picgather.core.model.ContractJson
import app.picgather.core.model.DriveRelayFile
import app.picgather.core.testing.ContractFixtures
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest

/** 테스트용 토큰 대역. 실제 Google 인가를 호출하지 않는다. */
class FakeTokens(private val failWith: DriveAuthorizationException? = null) : AccessTokenSource {
    var issued = 1
        private set
    val rejected = mutableListOf<String>()

    override fun token(): String {
        failWith?.let { throw it }
        return "token-$issued"
    }

    override fun refresh(rejected: String): String {
        this.rejected += rejected
        issued++
        return token()
    }
}

class RecordingSleeper : Sleeper {
    val sleeps = mutableListOf<Long>()

    override fun sleep(millis: Long) {
        sleeps += millis
    }
}

/** contracts/fixtures/drive-relay-file/jpeg-image.json */
fun relayFixture(): DriveRelayFile = ContractJson.decodeFromString(
    DriveRelayFile.serializer(),
    ContractFixtures.load("drive-relay-file").first { it.first == "jpeg-image.json" }.second
)

fun json(code: Int, body: String): MockResponse = MockResponse.Builder()
    .code(code)
    .setHeader("Content-Type", "application/json; charset=UTF-8")
    .body(body)
    .build()

fun session(location: String): MockResponse = MockResponse.Builder().code(200).setHeader("Location", location).build()

fun driveError(code: Int, reason: String): MockResponse = json(
    code,
    """{"error":{"code":$code,"message":"m","errors":[{"domain":"global","reason":"$reason","message":"m"}]}}"""
)

fun RecordedRequest.bodyJson(): JsonObject = Json.parseToJsonElement(requireNotNull(body).utf8()).jsonObject
