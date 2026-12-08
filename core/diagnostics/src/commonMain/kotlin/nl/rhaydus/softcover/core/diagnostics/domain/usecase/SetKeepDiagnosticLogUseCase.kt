package nl.rhaydus.softcover.core.diagnostics.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.diagnostics.domain.repository.DiagnosticLogRepository
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository

class SetKeepDiagnosticLogUseCase internal constructor(
    private val settingsRepository: SettingsRepository,
    private val diagnosticLogRepository: DiagnosticLogRepository,
) {
    suspend operator fun invoke(enabled: Boolean): Result<Unit> = runCatchingLogged {
        settingsRepository.setKeepDiagnosticLog(enabled = enabled)

        diagnosticLogRepository.setRecording(enabled = enabled)
    }
}
