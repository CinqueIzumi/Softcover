plugins {
    id("rhaydus.kmp.library")
    id("rhaydus.kmp.compose")
}

kotlin {
    androidLibrary {
        namespace = "nl.rhaydus.softcover.feature.reading"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:domain"))
            implementation(project(":core:book"))
            implementation(project(":core:personal"))
            implementation(project(":core:preferences"))
            implementation(project(":core:profile"))
            implementation(project(":core:progresssheet"))
            implementation(project(":core:notification"))
            api(project(":core:component"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:uibinding"))
            implementation(project(":core:presentation"))

            implementation(libs.rhaydus.coreCommon)
            implementation(libs.rhaydus.designsystemCore)
            implementation(libs.rhaydus.designsystemEditorial)
            implementation(libs.rhaydus.toad)

            implementation(libs.koin.compose.multiplatform)
            implementation(libs.paging.common)
            implementation(libs.paging.compose)
            implementation(libs.coil3)

            implementation(libs.voyager.navigator)
            implementation(libs.voyager.koin)
            api(libs.voyager.tabNavigator)
        }
    }
}
