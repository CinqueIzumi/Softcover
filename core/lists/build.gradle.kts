plugins {
    id("rhaydus.kmp.library")
}

kotlin {
    androidLibrary {
        namespace = "nl.rhaydus.softcover.core.lists"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:domain"))
            api(libs.paging.common)
            implementation(project(":core:database"))
            implementation(project(":core:network"))
            implementation(project(":core:book"))

            implementation(libs.rhaydus.coreCommon)
        }
    }
}
