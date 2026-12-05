package nl.rhaydus.softcover.feature.onboarding.presentation.collector

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.auth.domain.usecase.ObservePendingAuthorizationUrlUseCase
import nl.rhaydus.softcover.feature.onboarding.presentation.event.OnboardingEvent
import nl.rhaydus.softcover.feature.onboarding.presentation.screenmodel.OnboardingDependencies
import nl.rhaydus.softcover.feature.onboarding.presentation.state.LocalOnboardingVariables
import nl.rhaydus.softcover.feature.onboarding.presentation.state.OnboardingUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class PendingAuthorizationUrlCollectorTest {
    private lateinit var observePendingAuthorizationUrlUseCase: ObservePendingAuthorizationUrlUseCase
    private lateinit var dependencies: OnboardingDependencies
    private lateinit var pendingUrl: MutableStateFlow<String?>
    private lateinit var stateFlow: MutableStateFlow<OnboardingUiState>
    private lateinit var scope: ActionScope<OnboardingUiState, OnboardingEvent, LocalOnboardingVariables>

    @BeforeEach
    fun setUp() {
        pendingUrl = MutableStateFlow(null)
        observePendingAuthorizationUrlUseCase = mockk()
        dependencies = mockk(relaxed = true)
        stateFlow = MutableStateFlow(OnboardingUiState())

        every {
            observePendingAuthorizationUrlUseCase()
        } returns pendingUrl

        every {
            dependencies.observePendingAuthorizationUrlUseCase
        } returns observePendingAuthorizationUrlUseCase

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(LocalOnboardingVariables()),
            eventChannel = Channel<OnboardingEvent>(Channel.BUFFERED),
        )
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `follows the link a desktop sign-in is waiting on, and clears it when the wait ends`() = runTest {
            // ----- Arrange -----
            val collection = launch(UnconfinedTestDispatcher(testScheduler)) {
                PendingAuthorizationUrlCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            pendingUrl.value = "https://hardcover.app/oauth2/authorize?state=abc"
            val whileWaiting = stateFlow.value.pendingAuthorizationUrl

            pendingUrl.value = null
            val afterTheWait = stateFlow.value.pendingAuthorizationUrl

            // ----- Assert -----
            whileWaiting shouldBe "https://hardcover.app/oauth2/authorize?state=abc"
            afterTheWait shouldBe null

            collection.cancel()
        }
    }
}
