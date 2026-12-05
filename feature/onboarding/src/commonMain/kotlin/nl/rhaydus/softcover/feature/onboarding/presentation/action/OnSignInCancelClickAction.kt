package nl.rhaydus.softcover.feature.onboarding.presentation.action

import nl.rhaydus.softcover.core.component.sheet.isOpen
import nl.rhaydus.softcover.feature.onboarding.presentation.event.OnboardingEvent
import nl.rhaydus.softcover.feature.onboarding.presentation.screenmodel.OnboardingDependencies
import nl.rhaydus.softcover.feature.onboarding.presentation.state.LocalOnboardingVariables
import nl.rhaydus.softcover.feature.onboarding.presentation.state.OnboardingUiState
import nl.rhaydus.toad.ActionScope

internal data object OnSignInCancelClickAction : OnboardingAction {
    override suspend fun execute(
        dependencies: OnboardingDependencies,
        scope: ActionScope<OnboardingUiState, OnboardingEvent, LocalOnboardingVariables>,
    ) {
        // Once the loading sheet is open the credential is already saved, so cancelling no longer applies.
        if (scope.currentState.loadingSheet.isOpen) return

        scope.currentLocalVariables.signInJob?.cancel()

        scope.setLocalVariables { it.copy(signInJob = null) }

        scope.setState {
            it.copy(
                signInInFlight = false,
                signInLinkCopied = false,
            )
        }
    }
}
