package nl.rhaydus.softcover.core.preferences.di

import nl.rhaydus.softcover.core.preferences.data.datasource.CurrencyCatalog
import nl.rhaydus.softcover.core.preferences.data.datasource.JavaCurrencyCatalog
import nl.rhaydus.softcover.core.preferences.data.datastore.AppSettingsDataStore
import nl.rhaydus.softcover.core.preferences.data.datastore.createAppSettingsDataStore
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformPreferencesModule: Module = module {
    single<CurrencyCatalog> { JavaCurrencyCatalog() }

    single<AppSettingsDataStore> {
        val filesDir = androidContext().filesDir.path

        AppSettingsDataStore(
            store = createAppSettingsDataStore(FileSystem.SYSTEM) {
                "$filesDir/datastore/app_settings.json".toPath()
            },
        )
    }
}
