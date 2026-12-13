plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "app.picgather.core.media"
    compileSdk = 37
    defaultConfig {
        minSdk = 29
    }
    testOptions {
        targetSdk = 36
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    api(project(":core:model"))

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
