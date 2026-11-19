package app.picgather.core.model

import kotlinx.serialization.json.Json

/** 계약 JSON 직렬화 설정. 스키마의 additionalProperties=false 에 맞춰 모르는 필드를 거부한다. */
val ContractJson: Json =
    Json {
        ignoreUnknownKeys = false
        explicitNulls = false
        encodeDefaults = false
    }
