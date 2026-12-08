package nl.rhaydus.softcover.core.preferences.di

import nl.rhaydus.softcover.core.domain.platform.desktopAppDataDirectory
import nl.rhaydus.softcover.core.preferences.data.datasource.CurrencyCatalog
import nl.rhaydus.softcover.core.preferences.data.datasource.JavaCurrencyCatalog
import nl.rhaydus.softcover.core.preferences.data.datastore.AppSettingsDataStore
import nl.rhaydus.softcover.core.preferences.data.datastore.createAppSettingsDataStore
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformPreferencesModule: Module = module {
    single<CurrencyCatalog> { JavaCurrencyCatalog() }

    single<AppSettingsDataStore> {
        AppSettingsDataStore(
            store = createAppSettingsDataStore(FileSystem.SYSTEM) {
                "${desktopAppDataDirectory()}/app_settings.json".toPath()
            },
        )
    }
}
