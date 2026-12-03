package nl.rhaydus.softcover.core.diagnostics.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.diagnostics.domain.repository.DiagnosticLogRepository

class GetDiagnosticLogReportUseCase internal constructor(
    private val diagnosticLogRepository: DiagnosticLogRepository,
) {
    suspend operator fun invoke(): Result<String> = runCatchingLogged {
        diagnosticLogRepository.report()
    }
}
