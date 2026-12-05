package nl.rhaydus.softcover.feature.onboarding.presentation.screenmodel

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import nl.rhaydus.softcover.core.auth.domain.usecase.ObserveInterruptedSignInUseCase
import nl.rhaydus.softcover.core.auth.domain.usecase.ObservePendingAuthorizationUrlUseCase
import nl.rhaydus.softcover.core.auth.domain.usecase.SignInWithHardcoverUseCase
import nl.rhaydus.softcover.core.domain.account.InitializeUserIdAndBooksUseCase
import nl.rhaydus.softcover.core.domain.account.ResetUserDataUseCase
import nl.rhaydus.toad.ActionDependencies

internal class OnboardingDependencies(
    val initializeUserIdAndBooksUseCase: InitializeUserIdAndBooksUseCase,
    val resetUserDataUseCase: ResetUserDataUseCase,
    val signInWithHardcoverUseCase: SignInWithHardcoverUseCase,
    val observePendingAuthorizationUrlUseCase: ObservePendingAuthorizationUrlUseCase,
    val observeInterruptedSignInUseCase: ObserveInterruptedSignInUseCase,
    override val coroutineScope: CoroutineScope,
    override val mainDispatcher: CoroutineDispatcher,
) : ActionDependencies()
