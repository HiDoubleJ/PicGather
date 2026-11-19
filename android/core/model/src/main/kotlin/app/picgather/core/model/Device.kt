package app.picgather.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** contracts/schemas/device.schema.json (schemaVersion 1) 의 Kotlin 표현. */
@Serializable
data class Device(
    val schemaVersion: Int,
    val deviceId: String,
    val platform: Platform,
    val displayName: String,
    val appVersion: String? = null,
    val createdAt: String
)

@Serializable
enum class Platform {
    @SerialName("android")
    ANDROID,

    @SerialName("ios")
    IOS
}
