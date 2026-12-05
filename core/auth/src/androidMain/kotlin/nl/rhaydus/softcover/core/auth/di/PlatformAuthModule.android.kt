package nl.rhaydus.softcover.core.auth.di

import nl.rhaydus.platform.AndroidSecureStorage
import nl.rhaydus.platform.SecureStorage
import nl.rhaydus.softcover.core.auth.data.security.AndroidLegacySecureApiKeyStorage
import nl.rhaydus.softcover.core.auth.data.security.LegacySecureApiKeyStorage
import nl.rhaydus.softcover.core.auth.domain.launcher.AuthorizationLauncher
import nl.rhaydus.softcover.core.auth.launcher.AndroidAuthorizationLauncher
import nl.rhaydus.softcover.core.auth.launcher.OAuthRedirectReceiver
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.binds
import org.koin.dsl.module

internal actual val platformAuthModule: Module = module {
    single<SecureStorage> {
        AndroidSecureStorage(
            context = androidContext(),
            dispatchers = get(),
        )
    }

    single {
        AndroidAuthorizationLauncher(context = androidContext())
    } binds arrayOf(
        AuthorizationLauncher::class,
        OAuthRedirectReceiver::class,
    )

    single<LegacySecureApiKeyStorage> {
        AndroidLegacySecureApiKeyStorage(
            context = androidContext(),
            dispatchers = get(),
        )
    }
}
