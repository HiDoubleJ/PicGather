plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    api(project(":core:model"))
    api(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(project(":core:testing"))
    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver3)
}

tasks.withType<Test>().configureEach {
    systemProperty("contracts.dir", rootDir.resolve("../contracts").absolutePath)
    inputs.dir(rootDir.resolve("../contracts/fixtures")).withPropertyName("contractFixtures")
}
