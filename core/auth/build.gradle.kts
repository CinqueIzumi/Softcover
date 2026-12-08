plugins {
    id("rhaydus.kmp.library")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    androidLibrary {
        namespace = "nl.rhaydus.softcover.core.auth"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:domain"))
            implementation(project(":core:network"))
            implementation(project(":core:preferences"))

            implementation(libs.rhaydus.coreCommon)
            implementation(libs.rhaydus.corePlatform)

            implementation(libs.okio)
            implementation(libs.kotlinx.serialization.json)
        }

        androidMain.dependencies {
            implementation(libs.koin.android)
            implementation(libs.androidx.core.ktx)
        }

        jvmMain.dependencies {
            // The app constructs the namespaced KSafe and injects it into the foundation's
            // JvmSecureStorage (OS secret store + software fallback).
            implementation(libs.ksafe)
        }

        jvmTest.dependencies {
            implementation(libs.junit.api)
            runtimeOnly(libs.junit.engine)
            runtimeOnly(libs.junit.platform.launcher)
            implementation(libs.kotest)
        }
    }
}
