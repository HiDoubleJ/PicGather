package app.picgather.core.testing

import java.io.File

/**
 * contracts/fixtures/<schema>/ 아래 JSON fixture를 읽는다 (ADR-0006).
 * 경로는 Gradle 테스트 태스크가 시스템 프로퍼티 `contracts.dir`로 넘겨준다.
 */
object ContractFixtures {
    private val root: File by lazy {
        val path = requireNotNull(System.getProperty("contracts.dir")) {
            "System property 'contracts.dir' is not set. Configure it in the module's test task."
        }
        File(path).also { require(it.isDirectory) { "contracts dir not found: $it" } }
    }

    /** 스키마 이름(예: "device")의 fixture를 파일명 순으로 (파일명, 내용) 목록으로 돌려준다. */
    fun load(schema: String): List<Pair<String, String>> = File(root, "fixtures/$schema")
        .listFiles { f -> f.extension == "json" }
        .orEmpty()
        .sortedBy { it.name }
        .map { it.name to it.readText() }
}
