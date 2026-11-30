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
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetConfirmFinishedBooksAsFlowUseCase
import nl.rhaydus.softcover.feature.settings.presentation.event.SettingsScreenEvent
import nl.rhaydus.softcover.feature.settings.presentation.screenmodel.SettingsScreenDependencies
import nl.rhaydus.softcover.feature.settings.presentation.state.SettingsLocalVariables
import nl.rhaydus.softcover.feature.settings.presentation.state.SettingsScreenUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ConfirmFinishToggleRowCollectorTest {
    private lateinit var getConfirmFinishedBooksAsFlowUseCase: GetConfirmFinishedBooksAsFlowUseCase
    private lateinit var dependencies: SettingsScreenDependencies
    private lateinit var stateFlow: MutableStateFlow<SettingsScreenUiState>
    private lateinit var scope: ActionScope<SettingsScreenUiState, SettingsScreenEvent, SettingsLocalVariables>
    private lateinit var confirmFinishFlow: MutableSharedFlow<Boolean>

    @BeforeEach
    fun setUp() {
        confirmFinishFlow = MutableSharedFlow()
        getConfirmFinishedBooksAsFlowUseCase = mockk()
        stateFlow = MutableStateFlow(SettingsScreenUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(SettingsLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        every {
            getConfirmFinishedBooksAsFlowUseCase()
        } returns confirmFinishFlow

        dependencies = mockk<SettingsScreenDependencies>(relaxed = true).also { mock ->
            every {
                mock.getConfirmFinishedBooksAsFlowUseCase
            } returns getConfirmFinishedBooksAsFlowUseCase
        }
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `follows the preference as it is switched off and back on`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val collector = ConfirmFinishToggleRowCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            confirmFinishFlow.emit(false)
            val afterOff = stateFlow.value.confirmFinishToggleRow.checked
            confirmFinishFlow.emit(true)

            // ----- Assert -----
            afterOff shouldBe false
            stateFlow.value.confirmFinishToggleRow.checked shouldBe true
            job.cancel()
        }
    }
}
