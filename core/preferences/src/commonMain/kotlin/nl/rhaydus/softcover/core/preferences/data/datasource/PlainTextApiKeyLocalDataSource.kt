package nl.rhaydus.softcover.core.preferences.data.datasource

import kotlinx.coroutines.flow.firstOrNull
import nl.rhaydus.softcover.core.preferences.data.datastore.AppSettingsDataStore

interface PlainTextApiKeyLocalDataSource {
    suspend fun read(): String

    suspend fun clear()
}

internal class PlainTextApiKeyLocalDataSourceImpl(
    private val appSettingsDataStore: AppSettingsDataStore,
) : PlainTextApiKeyLocalDataSource {
    override suspend fun read(): String = appSettingsDataStore.store.data.firstOrNull()?.apiKey.orEmpty()

    override suspend fun clear() {
        appSettingsDataStore.store.updateData { it.copy(apiKey = "") }
    }
}
