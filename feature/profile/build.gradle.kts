plugins {
    id("rhaydus.kmp.library")
    id("rhaydus.kmp.compose")
}

kotlin {
    androidLibrary {
        namespace = "nl.rhaydus.softcover.feature.profile"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:book"))
            implementation(project(":core:domain"))
            implementation(project(":core:profile"))
            implementation(project(":core:preferences"))
            implementation(project(":core:component"))
            implementation(project(":core:corpus"))
            implementation(project(":core:uibinding"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:presentation"))

            implementation(libs.rhaydus.coreCommon)
            implementation(libs.rhaydus.designsystemCore)
            implementation(libs.rhaydus.designsystemImage)
            implementation(libs.rhaydus.toad)

            implementation(libs.koin.compose.multiplatform)

            implementation(libs.voyager.navigator)
            implementation(libs.voyager.koin)
        }
    }
}
