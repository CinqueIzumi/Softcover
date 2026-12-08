package nl.rhaydus.softcover.core.diagnostics.domain.usecase

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.diagnostics.domain.repository.DiagnosticLogRepository
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class SetKeepDiagnosticLogUseCaseTest {
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var diagnosticLogRepository: DiagnosticLogRepository
    private lateinit var useCase: SetKeepDiagnosticLogUseCase

    @BeforeEach
    fun setUp() {
        settingsRepository = mockk(relaxed = true)
        diagnosticLogRepository = mockk(relaxed = true)

        useCase = SetKeepDiagnosticLogUseCase(
            settingsRepository = settingsRepository,
            diagnosticLogRepository = diagnosticLogRepository,
        )
    }

    @Nested
    inner class Invoke {
        @Test
        fun `stores the choice, then switches recording to match`() = runTest {
            // ----- Arrange -----
            val enabled = false

            // ----- Act -----
            val result = useCase(enabled = enabled)

            // ----- Assert -----
            result.isSuccess shouldBe true

            coVerifyOrder {
                settingsRepository.setKeepDiagnosticLog(enabled = false)
                diagnosticLogRepository.setRecording(enabled = false)
            }
        }

        @Test
        fun `leaves recording alone when the choice fails to store`() = runTest {
            // ----- Arrange -----
            coEvery {
                settingsRepository.setKeepDiagnosticLog(enabled = true)
            } throws IllegalStateException("datastore write failed")

            // ----- Act -----
            val result = useCase(enabled = true)

            // ----- Assert -----
            result.isFailure shouldBe true

            coVerify(exactly = 0) { diagnosticLogRepository.setRecording(any()) }
        }
    }
}
