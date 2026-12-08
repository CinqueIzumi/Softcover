package nl.rhaydus.softcover.feature.profile.presentation.action

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.domain.connectivity.GetUnsyncedWriteCountUseCase
import nl.rhaydus.softcover.feature.profile.presentation.event.ProfileEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.ProfileDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.LocalProfileVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.LogOut
import nl.rhaydus.softcover.feature.profile.presentation.state.ProfileUiState
import nl.rhaydus.softcover.feature.profile.presentation.state.logOutSheet
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnLogOutSheetOpenActionTest {
    private lateinit var getUnsyncedWriteCountUseCase: GetUnsyncedWriteCountUseCase
    private lateinit var dependencies: ProfileDependencies
    private lateinit var stateFlow: MutableStateFlow<ProfileUiState>
    private lateinit var scope: ActionScope<ProfileUiState, ProfileEvent, LocalProfileVariables>

    @BeforeEach
    fun setUp() {
        getUnsyncedWriteCountUseCase = mockk()

        coEvery {
            getUnsyncedWriteCountUseCase()
        } returns Result.success(0)

        dependencies = mockk<ProfileDependencies>(relaxed = true)

        every {
            dependencies.getUnsyncedWriteCountUseCase
        } returns getUnsyncedWriteCountUseCase

        stateFlow = MutableStateFlow(ProfileUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(LocalProfileVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )
    }

    @Nested
    inner class Execute {
        @Test
        fun `opens the log-out sheet fresh from closed`() = runTest {
            // ----- Arrange -----
            val action = OnLogOutSheetOpenAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.logOutSheet shouldBe SheetSession.Open(model = logOutSheet(unsyncedWriteCount = 0))
        }

        @Test
        fun `opens with the number of writes that have not synced`() = runTest {
            // ----- Arrange -----
            coEvery {
                getUnsyncedWriteCountUseCase()
            } returns Result.success(3)

            val action = OnLogOutSheetOpenAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.logOutSheet shouldBe SheetSession.Open(model = logOutSheet(unsyncedWriteCount = 3))
        }

        @Test
        fun `opens with an unknown count when the count cannot be read`() = runTest {
            // ----- Arrange -----
            coEvery {
                getUnsyncedWriteCountUseCase()
            } returns Result.failure(IllegalStateException("database closed"))

            val action = OnLogOutSheetOpenAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.logOutSheet shouldBe SheetSession.Open(model = logOutSheet(unsyncedWriteCount = null))
        }

        @Test
        fun `drops a log-out recorded by a sheet that was still closing`() = runTest {
            // ----- Arrange -----
            stateFlow.value = ProfileUiState(
                logOutSheet = SheetSession.Open(
                    model = logOutSheet(unsyncedWriteCount = 0).requestingClose(),
                    pending = LogOut,
                ),
            )

            val action = OnLogOutSheetOpenAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.logOutSheet shouldBe SheetSession.Open(model = logOutSheet(unsyncedWriteCount = 0))
        }
    }
}
