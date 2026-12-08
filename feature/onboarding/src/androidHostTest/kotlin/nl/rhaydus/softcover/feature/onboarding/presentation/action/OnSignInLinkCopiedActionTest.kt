package nl.rhaydus.softcover.feature.onboarding.presentation.action

import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.feature.onboarding.presentation.event.OnboardingEvent
import nl.rhaydus.softcover.feature.onboarding.presentation.screenmodel.OnboardingDependencies
import nl.rhaydus.softcover.feature.onboarding.presentation.state.LocalOnboardingVariables
import nl.rhaydus.softcover.feature.onboarding.presentation.state.OnboardingUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnSignInLinkCopiedActionTest {
    @Nested
    inner class Execute {
        @Test
        fun `marks the sign-in link as copied`() = runTest {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(OnboardingUiState(signInInFlight = true))

            val scope = ActionScope<OnboardingUiState, OnboardingEvent, LocalOnboardingVariables>(
                stateFlow = stateFlow,
                localVariablesFlow = MutableStateFlow(LocalOnboardingVariables()),
                eventChannel = Channel(Channel.BUFFERED),
            )

            // ----- Act -----
            OnSignInLinkCopiedAction.execute(
                dependencies = mockk<OnboardingDependencies>(relaxed = true),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.signInLinkCopied shouldBe true
        }
    }
}
