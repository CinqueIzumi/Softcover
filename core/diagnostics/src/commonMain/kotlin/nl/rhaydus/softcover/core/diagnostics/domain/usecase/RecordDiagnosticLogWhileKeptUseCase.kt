package nl.rhaydus.softcover.core.diagnostics.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.diagnostics.domain.repository.DiagnosticLogRepository
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository

class RecordDiagnosticLogWhileKeptUseCase internal constructor(
    private val settingsRepository: SettingsRepository,
    private val diagnosticLogRepository: DiagnosticLogRepository,
) {
    suspend operator fun invoke() {
        settingsRepository.keepDiagnosticLog.collect { keepLog ->
            runCatchingLogged { diagnosticLogRepository.setRecording(enabled = keepLog) }
        }
    }
}
