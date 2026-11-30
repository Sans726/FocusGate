import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use(::load)
    }
}

val scheduleValidation = providers.gradleProperty("focusgate.validation").orNull == "true"
// Academic builds never inherit credentials from the host environment.
val focusGateMobileKey = localProperties.getProperty("focusgate.mobileKey")
    ?: "academic-example-not-a-secret"
val focusGateApiBase = localProperties.getProperty("focusgate.apiBase")
    ?: "https://focusgate.invalid"
require(focusGateApiBase.startsWith("https://") &&
    !focusGateApiBase.contains('"') && !focusGateApiBase.contains('\\') &&
    focusGateApiBase.none { it.isWhitespace() }) {
    "focusgate.apiBase debe ser una URL HTTPS sin espacios."
}

fun String.asBuildConfigString(): String =
    "\"" + replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.cherry.focusgate"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.cherry.focusgate"
        minSdk = 26
        targetSdk = 35
        versionCode = 13031
        versionName = "1.3.21"
        testInstrumentationRunner = "com.cherry.focusgate.ScheduleDeviceChecks"
        buildConfigField(
            "String",
            "FOCUSGATE_MOBILE_KEY",
            focusGateMobileKey.asBuildConfigString()
        )
        buildConfigField("String", "FOCUSGATE_API_BASE", focusGateApiBase.asBuildConfigString())
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = if (scheduleValidation) ".validation" else ".academic"
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

androidComponents {
    beforeVariants(selector().withBuildType("release")) {
        if (scheduleValidation) it.enable = false
    }
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:domain"))
    implementation(project(":core:network"))
    implementation(project(":core:storage"))

    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
