package nl.rhaydus.softcover.core.preferences.di

import nl.rhaydus.softcover.core.preferences.data.datasource.CurrencyCatalog
import nl.rhaydus.softcover.core.preferences.data.datasource.IosCurrencyCatalog
import nl.rhaydus.softcover.core.preferences.data.datastore.AppSettingsDataStore
import nl.rhaydus.softcover.core.preferences.data.datastore.createAppSettingsDataStore
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

actual val platformPreferencesModule: Module = module {
    single<CurrencyCatalog> { IosCurrencyCatalog() }

    single<AppSettingsDataStore> {
        AppSettingsDataStore(
            store = createAppSettingsDataStore(FileSystem.SYSTEM) {
                "${documentsDirectory()}/app_settings.json".toPath()
            },
        )
    }
}

private fun documentsDirectory(): String = NSSearchPathForDirectoriesInDomains(
    directory = NSDocumentDirectory,
    domainMask = NSUserDomainMask,
    expandTilde = true,
).first() as String
