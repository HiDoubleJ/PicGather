plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.spotless)
    alias(libs.plugins.detekt)
}

// 저장소 전체를 훑지 않고 검사 대상만 지정한다. 전체를 훑으면 같은 빌드의
// 다른 task가 build/ 아래 파일을 바꾸는 동안 경합으로 실패할 수 있다.
spotless {
    kotlin {
        target(
            subprojects.map { project ->
                fileTree(project.file("src")) { include("**/*.kt") }
            }
        )
        ktlint(libs.versions.ktlint.get())
    }
    kotlinGradle {
        target(
            allprojects.map { it.buildFile }.filter { it.exists() } +
                file("settings.gradle.kts")
        )
        ktlint(libs.versions.ktlint.get())
    }
}

dependencies {
    // Jetpack Compose 규칙 (detekt 2.0.0-alpha.6 기준으로 빌드된 버전)
    detektPlugins(libs.compose.rules.detekt)
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(files("config/detekt/detekt.yml"))
    source.setFrom(
        fileTree(rootDir) {
            include("**/src/main/kotlin/**", "**/src/test/kotlin/**")
            exclude("**/build/**")
        }
    )
}

// 모든 모듈의 단위 테스트를 한 번에 실행한다.
// Android 모듈은 testDebugUnitTest, 순수 Kotlin 모듈은 test. 모듈을 추가하면 여기에도 추가한다.
tasks.register("unitTest") {
    group = "verification"
    description = "Runs unit tests of every module (Android: debug variant, JVM: test)."
    dependsOn(
        ":app:testDebugUnitTest",
        ":core:designsystem:testDebugUnitTest",
        ":core:media:testDebugUnitTest",
        ":core:model:test",
        ":core:testing:test",
        ":provider:gdrive:test"
    )
}
