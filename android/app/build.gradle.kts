import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Sign in with Google의 서버(Web) 클라이언트 ID. 비밀값은 아니지만 하드코딩하지 않는다.
// local.properties(커밋 안 됨)의 picgather.googleServerClientId 또는 Gradle 속성으로 넣는다. 없으면 빈 값 → 앱이 "로그인 설정 없음"을 표시한다.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) file.inputStream().use(::load)
}
val googleServerClientId: String =
    providers.gradleProperty("picgather.googleServerClientId").orNull
        ?: localProperties.getProperty("picgather.googleServerClientId", "")

android {
    namespace = "app.picgather"
    compileSdk = 37

    defaultConfig {
        applicationId = "app.picgather"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "GOOGLE_SERVER_CLIENT_ID", "\"${googleServerClientId.replace("\"", "")}\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:model"))
    implementation(project(":core:media"))
    implementation(project(":provider:gdrive"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.play.services.auth)
    // android-media-watch-queue refined-prd "승인된 신규 의존성"
    implementation(libs.androidx.work.runtime)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.work.testing)
}
