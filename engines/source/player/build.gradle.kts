// The screen, menu, controls and saves of a game that's being played. JoyRide and JoyRide Engines both have it.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.phonegaminghub.player"
    compileSdk = 36
    defaultConfig {
        minSdk = 28
        ndk { abiFilters += providers.gradleProperty("abi").getOrElse("arm64-v8a") }
    }
    ndkVersion = "27.0.12077973"
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    api(platform(libs.compose.bom))
    api(libs.compose.material3)
    api(libs.activity.compose)
    api(libs.core.ktx)
    api(libs.lifecycle.viewmodel)
    api(libs.coroutines.android)
}
