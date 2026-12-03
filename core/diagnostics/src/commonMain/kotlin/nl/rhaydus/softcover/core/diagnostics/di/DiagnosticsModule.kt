package nl.rhaydus.softcover.core.diagnostics.di

import kotlinx.datetime.TimeZone
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.diagnostics.data.DiagnosticLogWriter
import nl.rhaydus.softcover.core.diagnostics.data.repository.DiagnosticLogRepositoryImpl
import nl.rhaydus.softcover.core.diagnostics.domain.repository.DiagnosticLogRepository
import nl.rhaydus.softcover.core.diagnostics.domain.usecase.GetDiagnosticLogReportUseCase
import nl.rhaydus.softcover.core.diagnostics.domain.usecase.RecordDiagnosticLogWhileKeptUseCase
import nl.rhaydus.softcover.core.diagnostics.domain.usecase.SetKeepDiagnosticLogUseCase
import nl.rhaydus.softcover.core.domain.di.dispatcherModule
import nl.rhaydus.softcover.core.preferences.di.preferencesModule
import org.koin.dsl.module
import kotlin.time.Clock

val diagnosticsModule = module {
    includes(
        platformDiagnosticsModule,
        dispatcherModule,
        preferencesModule,
    )

    single {
        DiagnosticLogWriter(
            localDataSource = get(),
            clock = Clock.System,
            timeZone = TimeZone.currentSystemDefault(),
            ioDispatcher = get<AppDispatchers>().io,
        )
    }

    single<DiagnosticLogRepository> {
        DiagnosticLogRepositoryImpl(
            localDataSource = get(),
            deviceInfoDataSource = get(),
            appVersionProvider = get(),
            dispatchers = get(),
        )
    }

    factory {
        SetKeepDiagnosticLogUseCase(
            settingsRepository = get(),
            diagnosticLogRepository = get(),
        )
    }

    factory {
        RecordDiagnosticLogWhileKeptUseCase(
            settingsRepository = get(),
            diagnosticLogRepository = get(),
        )
    }

    factory { GetDiagnosticLogReportUseCase(diagnosticLogRepository = get()) }
}
