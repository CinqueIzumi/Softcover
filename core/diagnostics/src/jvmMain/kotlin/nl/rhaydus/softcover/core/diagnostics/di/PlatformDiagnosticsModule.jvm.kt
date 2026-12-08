package nl.rhaydus.softcover.core.diagnostics.di

import nl.rhaydus.softcover.core.diagnostics.data.datasource.DeviceInfoDataSource
import nl.rhaydus.softcover.core.diagnostics.data.datasource.DeviceInfoDataSourceImpl
import nl.rhaydus.softcover.core.diagnostics.data.datasource.DiagnosticLogLocalDataSource
import nl.rhaydus.softcover.core.diagnostics.data.datasource.DiagnosticLogLocalDataSourceImpl
import nl.rhaydus.softcover.core.domain.platform.desktopAppDataDirectory
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformDiagnosticsModule: Module = module {
    single<DiagnosticLogLocalDataSource> {
        DiagnosticLogLocalDataSourceImpl(
            fileSystem = FileSystem.SYSTEM,
            path = "${desktopAppDataDirectory()}/diagnostic.log".toPath(),
        )
    }

    single<DeviceInfoDataSource> { DeviceInfoDataSourceImpl() }
}
