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

rootProject.name = "FocusGateAndroid"
include(":app")
include(":core:data")
include(":core:domain")
include(":core:network")
include(":core:storage")

if (providers.gradleProperty("focusgate.validation").orNull == "true") {
    include(":schedule-probe")
    project(":schedule-probe").projectDir = file("validation/schedule-probe")
}
