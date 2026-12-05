package nl.rhaydus.softcover.core.auth.di

import nl.rhaydus.softcover.core.auth.data.datasource.CredentialLocalDataSource
import nl.rhaydus.softcover.core.auth.data.datasource.CredentialLocalDataSourceImpl
import nl.rhaydus.softcover.core.auth.data.datasource.OAuthRemoteDataSource
import nl.rhaydus.softcover.core.auth.data.datasource.OAuthRemoteDataSourceImpl
import nl.rhaydus.softcover.core.auth.data.datasource.PendingAuthorizationLocalDataSource
import nl.rhaydus.softcover.core.auth.data.datasource.PendingAuthorizationLocalDataSourceImpl
import nl.rhaydus.softcover.core.auth.data.repository.CredentialRepositoryImpl
import nl.rhaydus.softcover.core.auth.domain.repository.CredentialRepository
import nl.rhaydus.softcover.core.auth.domain.usecase.AuthorizeWithHardcoverUseCase
import nl.rhaydus.softcover.core.auth.domain.usecase.IsSignedInWithLegacyKeyUseCase
import nl.rhaydus.softcover.core.auth.domain.usecase.ObserveInterruptedSignInUseCase
import nl.rhaydus.softcover.core.auth.domain.usecase.ObservePendingAuthorizationUrlUseCase
import nl.rhaydus.softcover.core.auth.domain.usecase.SignInWithHardcoverUseCase
import nl.rhaydus.softcover.core.domain.auth.AuthTokenProvider
import nl.rhaydus.softcover.core.domain.di.dispatcherModule
import nl.rhaydus.softcover.core.network.di.httpModule
import nl.rhaydus.softcover.core.preferences.di.preferencesModule
import org.koin.dsl.binds
import org.koin.dsl.module
import kotlin.time.Clock

val authModule = module {
    includes(
        platformAuthModule,
        dispatcherModule,
        httpModule,
        preferencesModule,
    )

    single<CredentialLocalDataSource> {
        CredentialLocalDataSourceImpl(
            secureStorage = get(),
            plainTextApiKeyLocalDataSource = get(),
            dispatchers = get(),
            legacySecureStorage = getOrNull(),
        )
    }

    single<PendingAuthorizationLocalDataSource> {
        PendingAuthorizationLocalDataSourceImpl(secureStorage = get())
    }

    single<OAuthRemoteDataSource> {
        OAuthRemoteDataSourceImpl(
            httpEngine = get(),
            appDispatchers = get(),
            clock = Clock.System,
        )
    }

    single {
        CredentialRepositoryImpl(
            credentialLocalDataSource = get(),
            oAuthRemoteDataSource = get(),
            pendingAuthorizationLocalDataSource = get(),
            clock = Clock.System,
        )
    } binds arrayOf(
        CredentialRepository::class,
        AuthTokenProvider::class,
    )

    factory {
        AuthorizeWithHardcoverUseCase(
            credentialRepository = get(),
            authorizationLauncher = get(),
        )
    }

    factory {
        SignInWithHardcoverUseCase(
            authorizeWithHardcoverUseCase = get(),
            credentialRepository = get(),
        )
    }

    factory {
        ObservePendingAuthorizationUrlUseCase(authorizationLauncher = get())
    }

    factory {
        ObserveInterruptedSignInUseCase(authorizationLauncher = get())
    }

    factory {
        IsSignedInWithLegacyKeyUseCase(authTokenProvider = get())
    }
}
