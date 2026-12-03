package nl.rhaydus.softcover.core.diagnostics.domain.repository

interface DiagnosticLogRepository {
    suspend fun setRecording(enabled: Boolean)

    suspend fun report(): String
}
