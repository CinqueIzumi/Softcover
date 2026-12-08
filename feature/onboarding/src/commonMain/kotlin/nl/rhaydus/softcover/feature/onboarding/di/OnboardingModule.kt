package nl.rhaydus.softcover.feature.onboarding.di

import nl.rhaydus.softcover.core.auth.di.authModule
import nl.rhaydus.softcover.core.domain.di.dispatcherModule
import nl.rhaydus.softcover.core.presentation.di.presentationModule
import nl.rhaydus.softcover.feature.onboarding.presentation.collector.InterruptedSignInCollector
import nl.rhaydus.softcover.feature.onboarding.presentation.collector.OnboardingCollector
import nl.rhaydus.softcover.feature.onboarding.presentation.collector.PendingAuthorizationUrlCollector
import nl.rhaydus.softcover.feature.onboarding.presentation.screenmodel.OnboardingScreenScreenModel
import org.koin.dsl.bind
import org.koin.dsl.module

val onboardingModule = module {
    includes(
        authModule,
        dispatcherModule,
        presentationModule,
    )

    factory {
        OnboardingScreenScreenModel(
            initializeUserIdAndBooksUseCase = get(),
            resetUserDataUseCase = get(),
            signInWithHardcoverUseCase = get(),
            observePendingAuthorizationUrlUseCase = get(),
            observeInterruptedSignInUseCase = get(),
            dispatchers = get(),
            initializers = getAll(),
        )
    }

    factory { PendingAuthorizationUrlCollector() } bind OnboardingCollector::class

    factory { InterruptedSignInCollector() } bind OnboardingCollector::class
}
