plugins {
    id("rhaydus.kmp.library")
    id("rhaydus.kmp.compose")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    androidLibrary {
        namespace = "nl.rhaydus.softcover.feature.explore"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:domain"))
            api(project(":core:book"))
            api(project(":core:identity"))
            implementation(project(":core:database"))
            implementation(project(":core:network"))
            api(project(":core:component"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:presentation"))
            implementation(project(":core:uibinding"))
            api(project(":core:preferences"))
            api(project(":core:lists"))

            implementation(libs.rhaydus.coreCommon)
            implementation(libs.rhaydus.designsystemCore)
            implementation(libs.rhaydus.designsystemEditorial)
            implementation(libs.rhaydus.toad)

            implementation(libs.paging.common)
            implementation(libs.paging.compose)

            implementation(libs.kotlinx.serialization.json)
            implementation(libs.datastore.core)
            implementation(libs.datastore.core.okio)
            implementation(libs.okio)

            implementation(libs.koin.compose.multiplatform)

            implementation(libs.voyager.navigator)
            implementation(libs.voyager.koin)
            api(libs.voyager.tabNavigator)
        }

        androidMain.dependencies {
            implementation(libs.koin.android)
        }
    }
}
