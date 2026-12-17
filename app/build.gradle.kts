
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.khayrummah.fund"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.khayrummah.fund"
        minSdk = 24
        targetSdk = 35
        versionCode = 3
        versionName = "1.2.0"

        buildConfigField(
            "String",
            "SHEETS_API_URL",
            "\"https://script.google.com/macros/s/AKfycbyeDNIWuXCSz4mUvbByZdNUiu2GCGU1w0tj1ITyBMGoAs_2hQz1sg14Ui0jWK5TPYLVeQ/exec\""
        )

        buildConfigField(
            "String",
            "AD_IMAGE_URL",
            "\"PASTE_BANNER_IMAGE_URL_HERE\""
        )

        buildConfigField(
            "String",
            "AD_CLICK_URL",
            "\"https://khayrummah.org\""
        )
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(
                org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))

    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.biometric:biometric:1.2.0-alpha05")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

    implementation("io.coil-kt:coil-compose:2.7.0")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.core:core-splashscreen:1.0.1")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
