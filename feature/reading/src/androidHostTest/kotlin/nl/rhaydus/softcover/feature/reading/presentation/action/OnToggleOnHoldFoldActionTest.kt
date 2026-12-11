package nl.rhaydus.softcover.feature.reading.presentation.action

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetOnHoldFoldedUseCase
import nl.rhaydus.softcover.feature.reading.presentation.event.ReadingScreenEvent
import nl.rhaydus.softcover.feature.reading.presentation.mapper.onHoldFoldFor
import nl.rhaydus.softcover.feature.reading.presentation.screenmodel.ReadingScreenDependencies
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingLocalVariables
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnToggleOnHoldFoldActionTest {
    private lateinit var dependencies: ReadingScreenDependencies
    private lateinit var setOnHoldFoldedUseCase: SetOnHoldFoldedUseCase
    private lateinit var stateFlow: MutableStateFlow<ReadingScreenUiState>
    private lateinit var scope: ActionScope<ReadingScreenUiState, ReadingScreenEvent, ReadingLocalVariables>

    @BeforeEach
    fun setUp() {
        setOnHoldFoldedUseCase = mockk()

        coEvery {
            setOnHoldFoldedUseCase(folded = any())
        } returns Result.success(Unit)

        dependencies = mockk<ReadingScreenDependencies>(relaxed = true).also { mock ->
            every {
                mock.setOnHoldFoldedUseCase
            } returns setOnHoldFoldedUseCase
        }

        stateFlow = MutableStateFlow(ReadingScreenUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(ReadingLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )
    }

    @Nested
    inner class Execute {
        @Test
        fun `folds an open group`() = runTest {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(
                onHoldFold = onHoldFoldFor(
                    bookCount = 0,
                    fanBooks = emptyList(),
                    folded = false,
                ),
            )

            // ----- Act -----
            OnToggleOnHoldFoldAction.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            coVerify(exactly = 1) {
                setOnHoldFoldedUseCase(folded = true)
            }
        }

        @Test
        fun `opens a folded group`() = runTest {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(
                onHoldFold = onHoldFoldFor(
                    bookCount = 0,
                    fanBooks = emptyList(),
                    folded = true,
                ),
            )

            // ----- Act -----
            OnToggleOnHoldFoldAction.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            coVerify(exactly = 1) {
                setOnHoldFoldedUseCase(folded = false)
            }
        }
    }
}
