package nl.rhaydus.softcover.core.diagnostics.domain.usecase

import io.mockk.coEvery
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.diagnostics.domain.repository.DiagnosticLogRepository
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecordDiagnosticLogWhileKeptUseCaseTest {
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var diagnosticLogRepository: DiagnosticLogRepository
    private lateinit var useCase: RecordDiagnosticLogWhileKeptUseCase

    @BeforeEach
    fun setUp() {
        settingsRepository = mockk()
        diagnosticLogRepository = mockk(relaxed = true)

        useCase = RecordDiagnosticLogWhileKeptUseCase(
            settingsRepository = settingsRepository,
            diagnosticLogRepository = diagnosticLogRepository,
        )
    }

    @Nested
    inner class Invoke {
        @Test
        fun `follows every stored choice`() = runTest {
            // ----- Arrange -----
            every {
                settingsRepository.keepDiagnosticLog
            } returns flowOf(
                true,
                false,
                true,
            )

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerifyOrder {
                diagnosticLogRepository.setRecording(enabled = true)
                diagnosticLogRepository.setRecording(enabled = false)
                diagnosticLogRepository.setRecording(enabled = true)
            }
        }

        @Test
        fun `keeps following after a switch fails`() = runTest {
            // ----- Arrange -----
            every {
                settingsRepository.keepDiagnosticLog
            } returns flowOf(
                false,
                true,
            )

            coEvery {
                diagnosticLogRepository.setRecording(enabled = false)
            } throws IllegalStateException("delete failed")

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerifyOrder {
                diagnosticLogRepository.setRecording(enabled = false)
                diagnosticLogRepository.setRecording(enabled = true)
            }
        }
    }
}
