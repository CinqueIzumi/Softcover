package nl.rhaydus.softcover.feature.onboarding.presentation.screenmodel

import cafe.adriel.voyager.core.model.screenModelScope
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.auth.domain.usecase.ObserveInterruptedSignInUseCase
import nl.rhaydus.softcover.core.auth.domain.usecase.ObservePendingAuthorizationUrlUseCase
import nl.rhaydus.softcover.core.auth.domain.usecase.SignInWithHardcoverUseCase
import nl.rhaydus.softcover.core.domain.account.InitializeUserIdAndBooksUseCase
import nl.rhaydus.softcover.core.domain.account.ResetUserDataUseCase
import nl.rhaydus.softcover.feature.onboarding.presentation.action.OnboardingAction
import nl.rhaydus.softcover.feature.onboarding.presentation.collector.OnboardingCollector
import nl.rhaydus.softcover.feature.onboarding.presentation.event.OnboardingEvent
import nl.rhaydus.softcover.feature.onboarding.presentation.state.LocalOnboardingVariables
import nl.rhaydus.softcover.feature.onboarding.presentation.state.OnboardingUiState
import nl.rhaydus.toad.ToadScreenModel

internal class OnboardingScreenScreenModel(
    val initializeUserIdAndBooksUseCase: InitializeUserIdAndBooksUseCase,
    val resetUserDataUseCase: ResetUserDataUseCase,
    val signInWithHardcoverUseCase: SignInWithHardcoverUseCase,
    val observePendingAuthorizationUrlUseCase: ObservePendingAuthorizationUrlUseCase,
    val observeInterruptedSignInUseCase: ObserveInterruptedSignInUseCase,
    dispatchers: AppDispatchers,
    initializers: List<OnboardingCollector>,
) : ToadScreenModel<OnboardingUiState, OnboardingEvent, OnboardingDependencies, OnboardingCollector, LocalOnboardingVariables>(
        initializers = initializers,
        initialState = OnboardingUiState(),
        initialLocalVariables = LocalOnboardingVariables(),
    ) {
    override val dependencies: OnboardingDependencies = OnboardingDependencies(
        initializeUserIdAndBooksUseCase = initializeUserIdAndBooksUseCase,
        resetUserDataUseCase = resetUserDataUseCase,
        signInWithHardcoverUseCase = signInWithHardcoverUseCase,
        observePendingAuthorizationUrlUseCase = observePendingAuthorizationUrlUseCase,
        observeInterruptedSignInUseCase = observeInterruptedSignInUseCase,
        mainDispatcher = dispatchers.main,
        coroutineScope = screenModelScope,
    )

    init {
        startInitializers()
    }

    fun runAction(action: OnboardingAction) = dispatch(action)
}
