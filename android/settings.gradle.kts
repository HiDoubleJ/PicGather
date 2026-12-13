pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "PicGather"

include(":app")
include(":core:model")
include(":core:designsystem")
include(":core:testing")
include(":core:media")
include(":provider:gdrive")
