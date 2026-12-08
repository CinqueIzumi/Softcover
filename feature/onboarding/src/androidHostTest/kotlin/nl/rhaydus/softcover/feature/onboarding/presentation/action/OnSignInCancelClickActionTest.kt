package nl.rhaydus.softcover.feature.onboarding.presentation.action

import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.feature.onboarding.presentation.event.OnboardingEvent
import nl.rhaydus.softcover.feature.onboarding.presentation.screenmodel.OnboardingDependencies
import nl.rhaydus.softcover.feature.onboarding.presentation.state.LocalOnboardingVariables
import nl.rhaydus.softcover.feature.onboarding.presentation.state.OnboardingUiState
import nl.rhaydus.softcover.feature.onboarding.presentation.state.onboardingLoadingSheet
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnSignInCancelClickActionTest {
    private lateinit var dependencies: OnboardingDependencies
    private lateinit var signInJob: Job
    private lateinit var stateFlow: MutableStateFlow<OnboardingUiState>
    private lateinit var localVariablesFlow: MutableStateFlow<LocalOnboardingVariables>
    private lateinit var scope: ActionScope<OnboardingUiState, OnboardingEvent, LocalOnboardingVariables>

    @BeforeEach
    fun setUp() {
        dependencies = mockk(relaxed = true)
        signInJob = Job()

        stateFlow = MutableStateFlow(OnboardingUiState(signInInFlight = true))

        localVariablesFlow = MutableStateFlow(LocalOnboardingVariables(signInJob = signInJob))

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = localVariablesFlow,
            eventChannel = Channel(Channel.BUFFERED),
        )
    }

    @Nested
    inner class Execute {
        @Test
        fun `cancels the waiting sign-in and returns to the ready state without a notice`() = runTest {
            // ----- Arrange -----
            stateFlow.value = stateFlow.value.copy(signInLinkCopied = true)

            // ----- Act -----
            OnSignInCancelClickAction.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            signInJob.isCancelled shouldBe true
            localVariablesFlow.value.signInJob shouldBe null
            stateFlow.value.signInInFlight shouldBe false
            stateFlow.value.signInLinkCopied shouldBe false
            stateFlow.value.signInNotice shouldBe null
        }

        @Test
        fun `leaves the sign-in running once the account is loading`() = runTest {
            // ----- Arrange -----
            stateFlow.value = stateFlow.value.copy(
                loadingSheet = SheetSession.Open(model = onboardingLoadingSheet(progress = 0.2f)),
            )

            // ----- Act -----
            OnSignInCancelClickAction.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            signInJob.isCancelled shouldBe false
            stateFlow.value.signInInFlight shouldBe true
        }
    }
}
