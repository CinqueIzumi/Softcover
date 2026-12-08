package nl.rhaydus.softcover.core.diagnostics.di

import nl.rhaydus.softcover.core.diagnostics.data.datasource.DeviceInfoDataSource
import nl.rhaydus.softcover.core.diagnostics.data.datasource.DeviceInfoDataSourceImpl
import nl.rhaydus.softcover.core.diagnostics.data.datasource.DiagnosticLogLocalDataSource
import nl.rhaydus.softcover.core.diagnostics.data.datasource.DiagnosticLogLocalDataSourceImpl
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

internal actual val platformDiagnosticsModule: Module = module {
    single<DiagnosticLogLocalDataSource> {
        DiagnosticLogLocalDataSourceImpl(
            fileSystem = FileSystem.SYSTEM,
            path = "${applicationSupportDirectory()}/diagnostic.log".toPath(),
        )
    }

    single<DeviceInfoDataSource> { DeviceInfoDataSourceImpl() }
}

private fun applicationSupportDirectory(): String = NSSearchPathForDirectoriesInDomains(
    directory = NSApplicationSupportDirectory,
    domainMask = NSUserDomainMask,
    expandTilde = true,
).first() as String
