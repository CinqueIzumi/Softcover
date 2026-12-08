package nl.rhaydus.softcover.feature.onboarding.presentation.collector

import nl.rhaydus.softcover.feature.onboarding.presentation.action.OnSignInClickAction
import nl.rhaydus.softcover.feature.onboarding.presentation.event.OnboardingEvent
import nl.rhaydus.softcover.feature.onboarding.presentation.screenmodel.OnboardingDependencies
import nl.rhaydus.softcover.feature.onboarding.presentation.state.LocalOnboardingVariables
import nl.rhaydus.softcover.feature.onboarding.presentation.state.OnboardingUiState
import nl.rhaydus.toad.ActionScope

internal class InterruptedSignInCollector : OnboardingCollector {
    override suspend fun onLaunch(
        scope: ActionScope<OnboardingUiState, OnboardingEvent, LocalOnboardingVariables>,
        dependencies: OnboardingDependencies,
    ) {
        dependencies.observeInterruptedSignInUseCase().collect { interrupted ->
            if (interrupted) {
                OnSignInClickAction.execute(
                    dependencies = dependencies,
                    scope = scope,
                )
            }
        }
    }
}
