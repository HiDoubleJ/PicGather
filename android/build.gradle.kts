plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.spotless)
    alias(libs.plugins.detekt)
}

spotless {
    kotlin {
        target("**/*.kt")
        targetExclude("**/build/**")
        ktlint(libs.versions.ktlint.get())
    }
    kotlinGradle {
        target("**/*.gradle.kts")
        targetExclude("**/build/**")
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
        ":core:model:test",
        ":core:testing:test"
    )
}
