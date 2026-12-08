package nl.rhaydus.softcover.feature.onboarding.presentation.collector

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.auth.domain.usecase.ObserveInterruptedSignInUseCase
import nl.rhaydus.softcover.feature.onboarding.presentation.event.OnboardingEvent
import nl.rhaydus.softcover.feature.onboarding.presentation.screenmodel.OnboardingDependencies
import nl.rhaydus.softcover.feature.onboarding.presentation.state.LocalOnboardingVariables
import nl.rhaydus.softcover.feature.onboarding.presentation.state.OnboardingUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class InterruptedSignInCollectorTest {
    private lateinit var observeInterruptedSignInUseCase: ObserveInterruptedSignInUseCase
    private lateinit var dependencies: OnboardingDependencies
    private lateinit var interrupted: MutableStateFlow<Boolean>
    private lateinit var stateFlow: MutableStateFlow<OnboardingUiState>
    private lateinit var scope: ActionScope<OnboardingUiState, OnboardingEvent, LocalOnboardingVariables>

    @BeforeEach
    fun setUp() {
        interrupted = MutableStateFlow(false)
        observeInterruptedSignInUseCase = mockk()
        dependencies = mockk(relaxed = true)
        stateFlow = MutableStateFlow(OnboardingUiState())

        every {
            observeInterruptedSignInUseCase()
        } returns interrupted

        every {
            dependencies.observeInterruptedSignInUseCase
        } returns observeInterruptedSignInUseCase

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(LocalOnboardingVariables()),
            eventChannel = Channel<OnboardingEvent>(Channel.BUFFERED),
        )
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `leaves the sign-in alone while no redirect is waiting`() = runTest {
            // ----- Arrange -----
            interrupted.value = false

            // ----- Act -----
            val collection = launch(UnconfinedTestDispatcher(testScheduler)) {
                InterruptedSignInCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Assert -----
            stateFlow.value.signInInFlight shouldBe false

            collection.cancel()
        }

        @Test
        fun `starts the sign-in when a redirect arrived with nothing waiting for it`() = runTest {
            // ----- Arrange -----
            val collection = launch(UnconfinedTestDispatcher(testScheduler)) {
                InterruptedSignInCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            interrupted.value = true

            // ----- Assert -----
            stateFlow.value.signInInFlight shouldBe true

            collection.cancel()
        }
    }
}
