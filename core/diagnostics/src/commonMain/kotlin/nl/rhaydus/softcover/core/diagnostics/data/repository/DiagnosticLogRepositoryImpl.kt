package nl.rhaydus.softcover.core.diagnostics.data.repository

import kotlinx.coroutines.withContext
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.diagnostics.data.LineRedactor
import nl.rhaydus.softcover.core.diagnostics.data.datasource.DeviceInfoDataSource
import nl.rhaydus.softcover.core.diagnostics.data.datasource.DiagnosticLogLocalDataSource
import nl.rhaydus.softcover.core.diagnostics.domain.repository.DiagnosticLogRepository
import nl.rhaydus.softcover.core.domain.app.AppVersionProvider

internal class DiagnosticLogRepositoryImpl(
    private val localDataSource: DiagnosticLogLocalDataSource,
    private val deviceInfoDataSource: DeviceInfoDataSource,
    private val appVersionProvider: AppVersionProvider,
    private val dispatchers: AppDispatchers,
) : DiagnosticLogRepository {
    override suspend fun setRecording(enabled: Boolean) {
        withContext(dispatchers.io) { localDataSource.setRecording(enabled = enabled) }
    }

    override suspend fun report(): String {
        val version = appVersionProvider.versionInfo
        val header = listOf("Softcover ${version.name} (${version.code})") + deviceInfoDataSource.headerLines()
        val log = withContext(dispatchers.io) { localDataSource.read() }.orEmpty()

        val redactedHeader = LineRedactor.redact(
            header.joinToString(
                separator = "\n",
                postfix = "\n\n",
            ),
        )

        return redactedHeader + log
    }
}
