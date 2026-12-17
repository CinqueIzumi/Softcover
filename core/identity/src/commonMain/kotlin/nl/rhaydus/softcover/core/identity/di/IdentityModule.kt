package nl.rhaydus.softcover.core.identity.di

import nl.rhaydus.softcover.core.domain.di.dispatcherModule
import nl.rhaydus.softcover.core.identity.data.repository.UserIdentityRepositoryImpl
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import nl.rhaydus.softcover.core.identity.domain.usecase.GetUserIdAsFlowUseCase
import nl.rhaydus.softcover.core.identity.domain.usecase.GetUserIdUseCase
import nl.rhaydus.softcover.core.preferences.di.preferencesModule
import org.koin.dsl.module

val identityModule = module {
    includes(
        dispatcherModule,
        preferencesModule,
    )

    single<UserIdentityRepository> {
        UserIdentityRepositoryImpl(settingsRepository = get())
    }

    factory { GetUserIdUseCase(userIdentityRepository = get()) }

    factory { GetUserIdAsFlowUseCase(userIdentityRepository = get()) }
}
