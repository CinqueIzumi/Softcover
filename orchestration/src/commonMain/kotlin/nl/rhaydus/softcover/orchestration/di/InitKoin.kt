package nl.rhaydus.softcover.orchestration.di

import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import nl.rhaydus.common.AppLog
import nl.rhaydus.common.runCatchingCancellable
import nl.rhaydus.platform.NetworkAvailability
import nl.rhaydus.softcover.core.diagnostics.data.DiagnosticLogWriter
import nl.rhaydus.softcover.core.diagnostics.data.installCrashLogging
import nl.rhaydus.softcover.core.diagnostics.domain.usecase.RecordDiagnosticLogWhileKeptUseCase
import nl.rhaydus.softcover.core.domain.connectivity.ListWriteDrainer
import nl.rhaydus.softcover.core.domain.connectivity.QuoteWriteDrainer
import nl.rhaydus.softcover.core.domain.connectivity.UserBookWriteDrainer
import nl.rhaydus.softcover.core.domain.model.ApplicationScope
import nl.rhaydus.softcover.core.identity.domain.usecase.GetUserIdAsFlowUseCase
import org.koin.core.Koin
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

/**
 * Single shared Koin bootstrap. The cross-platform [App] composable assumes Koin is already started,
 * so every platform entry point (Android `SoftCoverApp`, the iOS `MainViewController`, the desktop
 * `main`) calls this once at launch.
 *
 * The shared [softcoverModules] are always registered; each platform contributes its own extras
 * through [platformDeclaration] — Android passes `androidContext()` plus its `appModule` /
 * `debugRoutesModule`, iOS passes `iosAppModule`, desktop its `desktopAppModule`. Keeping the
 * declaration a lambda means no platform-only Koin API (e.g. `androidContext`) leaks into common.
 */
fun initKoin(platformDeclaration: KoinAppDeclaration = {}): KoinApplication = startKoin {
    modules(softcoverModules)
    platformDeclaration()
}

/**
 * Platform-neutral post-Koin startup wiring, shared by every entry point so it can't drift between
 * platforms.
 */
fun startAppServices(
    koin: Koin,
    consoleLogging: Boolean,
) {
    val appScope = koin.get<ApplicationScope>().scope
    val diagnosticLog = koin.get<DiagnosticLogWriter>()

    AppLog.install(
        tag = "Softcover",
        debug = consoleLogging,
        writers = listOf(diagnosticLog),
    )

    appScope.launch { koin.get<RecordDiagnosticLogWhileKeptUseCase>().invoke() }
    diagnosticLog.start(appScope)
    installCrashLogging(diagnosticLog = diagnosticLog)

    NetworkAvailability.install(koin.get())

    koin.get<UserBookWriteDrainer>().start(appScope)
    koin.get<ListWriteDrainer>().start(appScope)
    koin.get<QuoteWriteDrainer>().start(appScope)

    appScope.launch {
        runCatchingCancellable { koin.get<GetUserIdAsFlowUseCase>().invoke().firstOrNull() }
    }

    startPlatformAppServices(koin)
}
