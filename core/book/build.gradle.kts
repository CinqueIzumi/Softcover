plugins {
    id("rhaydus.kmp.library")
}

kotlin {
    androidLibrary {
        namespace = "nl.rhaydus.softcover.core.book"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:domain"))
            api(libs.paging.common)
            implementation(project(":core:database"))
            implementation(project(":core:deadlines"))
            implementation(project(":core:identity"))
            api(project(":core:network"))

            implementation(libs.rhaydus.coreCommon)
            implementation(libs.rhaydus.corePlatform)
            implementation(libs.okio)
        }

        androidMain.dependencies {
            implementation(libs.koin.android)
        }
    }
}
