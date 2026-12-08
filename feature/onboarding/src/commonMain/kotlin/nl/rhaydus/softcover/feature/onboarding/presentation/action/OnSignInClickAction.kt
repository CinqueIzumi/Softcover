package nl.rhaydus.softcover.feature.onboarding.presentation.action

import nl.rhaydus.softcover.core.auth.domain.model.SignInOutcome
import nl.rhaydus.softcover.core.component.sheet.open
import nl.rhaydus.softcover.core.component.sheet.requestClose
import nl.rhaydus.softcover.core.component.sheet.withModel
import nl.rhaydus.softcover.core.presentation.error.SIGN_IN_NOT_FINISHED_NOTICE
import nl.rhaydus.softcover.core.presentation.error.toSignInNotice
import nl.rhaydus.softcover.feature.onboarding.presentation.event.OnboardingEvent
import nl.rhaydus.softcover.feature.onboarding.presentation.screenmodel.OnboardingDependencies
import nl.rhaydus.softcover.feature.onboarding.presentation.state.LocalOnboardingVariables
import nl.rhaydus.softcover.feature.onboarding.presentation.state.OnboardingUiState
import nl.rhaydus.softcover.feature.onboarding.presentation.state.onboardingLoadingSheet
import nl.rhaydus.toad.ActionScope

internal data object OnSignInClickAction : OnboardingAction {
    override suspend fun execute(
        dependencies: OnboardingDependencies,
        scope: ActionScope<OnboardingUiState, OnboardingEvent, LocalOnboardingVariables>,
    ) {
        if (scope.currentState.signInInFlight) return

        scope.setState {
            it.copy(
                signInInFlight = true,
                signInLinkCopied = false,
                signInNotice = null,
            )
        }

        val signInJob = dependencies.launch {
            // Clears the stored credential, so it must run before the sign-in saves a new one.
            val resetError = dependencies.resetUserDataUseCase().exceptionOrNull()

            if (resetError != null) {
                stopSignIn(
                    scope = scope,
                    error = resetError,
                )

                return@launch
            }

            val signIn = dependencies.signInWithHardcoverUseCase()
            val signInError = signIn.exceptionOrNull()

            if (signInError != null) {
                stopSignIn(
                    scope = scope,
                    error = signInError,
                )

                return@launch
            }

            if (signIn.getOrNull() == SignInOutcome.NOT_FINISHED) {
                scope.setState {
                    it.copy(
                        signInInFlight = false,
                        signInNotice = SIGN_IN_NOT_FINISHED_NOTICE,
                    )
                }

                return@launch
            }

            scope.setState {
                it.copy(loadingSheet = it.loadingSheet.open(model = onboardingLoadingSheet(progress = 0.2f)))
            }

            dependencies.initializeUserIdAndBooksUseCase()
                .onFailure { error ->
                    stopSignIn(
                        scope = scope,
                        error = error,
                    )
                }
                .onSuccess {
                    scope.setState { state ->
                        state.copy(loadingSheet = state.loadingSheet.withModel { sheet -> sheet.copy(progress = 1f) })
                    }

                    scope.sendEvent(event = OnboardingEvent.SignedInEvent())
                }
        }

        scope.setLocalVariables { it.copy(signInJob = signInJob) }
    }

    private fun stopSignIn(
        scope: ActionScope<OnboardingUiState, OnboardingEvent, LocalOnboardingVariables>,
        error: Throwable,
    ) {
        scope.setState {
            it.copy(
                signInInFlight = false,
                loadingSheet = it.loadingSheet
                    .withModel { sheet -> sheet.copy(progress = 0f) }
                    .requestClose(),
                signInNotice = error.toSignInNotice(fallback = SETUP_FAILED_MESSAGE),
            )
        }

        scope.sendEvent(event = OnboardingEvent.SignInFailedEvent())
    }

    private const val SETUP_FAILED_MESSAGE = "Something went wrong setting up your account. Please try again."
}
