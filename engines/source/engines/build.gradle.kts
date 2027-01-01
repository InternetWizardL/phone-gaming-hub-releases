// JoyRide Engines: plays what JoyRide can't have engines for itself, because all of them are under the GPL. So is this app, and the
// player that it shares with JoyRide. tools/export_engines.sh makes a project of just these two, for its public source.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val enginesVersion = providers.gradleProperty("enginesVersion").get()
val key = file("../app/signing/hub.p12") // Not in the public source. JoyRide only starts an app that has the same key.

android {
    namespace = "dev.phonegaminghub.engines"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.phonegaminghub.engines"
        minSdk = 28
        targetSdk = 36
        versionCode = enginesVersion.split('.').map(String::toInt).let { (major, minor, patch) -> major * 10_000 + minor * 100 + patch }
        versionName = enginesVersion
        // -Pabi=x86_64 makes one for the Android emulator.
        ndk { abiFilters += providers.gradleProperty("abi").getOrElse("arm64-v8a") }
    }

    ndkVersion = "27.0.12077973"
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    if (key.exists()) {
        signingConfigs {
            create("release") {
                val secret = key.resolveSibling("password.txt").readText().trim()
                storeFile = key
                storePassword = secret
                keyAlias = "hub"
                keyPassword = secret
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName(if (key.exists()) "release" else "debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    packaging { jniLibs.useLegacyPackaging = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    sourceSets["test"].kotlin.srcDir("../player/src/shared-test/java")
    testOptions { unitTests.isIncludeAndroidResources = true }
    lint { checkReleaseBuilds = false }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation(project(":player"))

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test)
    debugImplementation(libs.compose.ui.test.manifest)
}
