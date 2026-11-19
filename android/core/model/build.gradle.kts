plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(libs.kotlinx.serialization.json)

    testImplementation(project(":core:testing"))
    testImplementation(libs.junit)
}

tasks.withType<Test>().configureEach {
    systemProperty("contracts.dir", rootDir.resolve("../contracts").absolutePath)
    inputs.dir(rootDir.resolve("../contracts/fixtures")).withPropertyName("contractFixtures")
}
