package nl.rhaydus.softcover.feature.settings.presentation.collector

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetKeepDiagnosticLogAsFlowUseCase
import nl.rhaydus.softcover.feature.settings.presentation.event.SettingsScreenEvent
import nl.rhaydus.softcover.feature.settings.presentation.screenmodel.SettingsScreenDependencies
import nl.rhaydus.softcover.feature.settings.presentation.state.SettingsLocalVariables
import nl.rhaydus.softcover.feature.settings.presentation.state.SettingsScreenUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class KeepDiagnosticLogToggleRowCollectorTest {
    private lateinit var getKeepDiagnosticLogAsFlowUseCase: GetKeepDiagnosticLogAsFlowUseCase
    private lateinit var dependencies: SettingsScreenDependencies
    private lateinit var stateFlow: MutableStateFlow<SettingsScreenUiState>
    private lateinit var scope: ActionScope<SettingsScreenUiState, SettingsScreenEvent, SettingsLocalVariables>
    private lateinit var keepLogFlow: MutableSharedFlow<Boolean>

    @BeforeEach
    fun setUp() {
        keepLogFlow = MutableSharedFlow()
        getKeepDiagnosticLogAsFlowUseCase = mockk()
        stateFlow = MutableStateFlow(SettingsScreenUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(SettingsLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        every {
            getKeepDiagnosticLogAsFlowUseCase()
        } returns keepLogFlow

        dependencies = mockk<SettingsScreenDependencies>(relaxed = true).also { mock ->
            every {
                mock.getKeepDiagnosticLogAsFlowUseCase
            } returns getKeepDiagnosticLogAsFlowUseCase
        }
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `follows the switch as it is turned off and back on`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val collector = KeepDiagnosticLogToggleRowCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            keepLogFlow.emit(false)
            val afterOff = stateFlow.value.keepDiagnosticLogToggleRow.checked
            keepLogFlow.emit(true)

            // ----- Assert -----
            afterOff shouldBe false
            stateFlow.value.keepDiagnosticLogToggleRow.checked shouldBe true
            job.cancel()
        }
    }
}
