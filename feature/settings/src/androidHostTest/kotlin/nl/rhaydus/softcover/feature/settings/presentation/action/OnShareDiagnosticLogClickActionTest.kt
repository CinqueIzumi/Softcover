package nl.rhaydus.softcover.feature.settings.presentation.action

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import io.mockk.verify
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.designsystem.util.SnackBarManager
import nl.rhaydus.softcover.core.diagnostics.domain.usecase.GetDiagnosticLogReportUseCase
import nl.rhaydus.softcover.feature.settings.presentation.event.SettingsScreenEvent
import nl.rhaydus.softcover.feature.settings.presentation.screenmodel.SettingsScreenDependencies
import nl.rhaydus.softcover.feature.settings.presentation.state.SettingsLocalVariables
import nl.rhaydus.softcover.feature.settings.presentation.state.SettingsScreenUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnShareDiagnosticLogClickActionTest {
    private lateinit var getDiagnosticLogReportUseCase: GetDiagnosticLogReportUseCase
    private lateinit var dependencies: SettingsScreenDependencies
    private lateinit var eventChannel: Channel<SettingsScreenEvent>
    private lateinit var scope: ActionScope<SettingsScreenUiState, SettingsScreenEvent, SettingsLocalVariables>

    @BeforeEach
    fun setUp() {
        getDiagnosticLogReportUseCase = mockk()

        eventChannel = Channel(Channel.BUFFERED)

        scope = ActionScope(
            stateFlow = MutableStateFlow(SettingsScreenUiState()),
            localVariablesFlow = MutableStateFlow(SettingsLocalVariables()),
            eventChannel = eventChannel,
        )

        dependencies = mockk<SettingsScreenDependencies>(relaxed = true).also { mock ->
            every {
                mock.getDiagnosticLogReportUseCase
            } returns getDiagnosticLogReportUseCase
        }

        mockkObject(SnackBarManager)

        every {
            SnackBarManager.showSnackbar(
                title = any(),
                duration = any(),
            )
        } returns Unit
    }

    @AfterEach
    fun tearDown() {
        unmockkObject(SnackBarManager)
    }

    @Nested
    inner class Execute {
        @Test
        fun `asks the screen to share the report`() = runTest {
            // ----- Arrange -----
            coEvery {
                getDiagnosticLogReportUseCase()
            } returns Result.success("Softcover 3.3.0 (120)\n\nlog")

            // ----- Act -----
            OnShareDiagnosticLogClickAction().execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            eventChannel.tryReceive().getOrNull() shouldBe SettingsScreenEvent.ShareDiagnosticLog(
                fileName = "softcover-diagnostic-log.txt",
                report = "Softcover 3.3.0 (120)\n\nlog",
            )

            verify(exactly = 0) {
                SnackBarManager.showSnackbar(
                    title = any(),
                    duration = any(),
                )
            }
        }

        @Test
        fun `says the log could not be shared when the report fails`() = runTest {
            // ----- Arrange -----
            coEvery {
                getDiagnosticLogReportUseCase()
            } returns Result.failure(IllegalStateException("unreadable log"))

            // ----- Act -----
            OnShareDiagnosticLogClickAction().execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            eventChannel.tryReceive().getOrNull() shouldBe null

            verify(exactly = 1) {
                SnackBarManager.showSnackbar(
                    title = "Couldn't share the log. Try again.",
                    duration = any(),
                )
            }
        }
    }
}
