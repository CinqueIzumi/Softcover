package nl.rhaydus.softcover.core.auth.di

import nl.rhaydus.platform.IosSecureStorage
import nl.rhaydus.platform.SecureStorage
import nl.rhaydus.softcover.core.auth.data.security.IosLegacySecureApiKeyStorage
import nl.rhaydus.softcover.core.auth.data.security.LegacySecureApiKeyStorage
import nl.rhaydus.softcover.core.auth.domain.launcher.AuthorizationLauncher
import nl.rhaydus.softcover.core.auth.launcher.IosAuthorizationLauncher
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformAuthModule: Module = module {
    single<SecureStorage> {
        IosSecureStorage(dispatchers = get())
    }

    single<AuthorizationLauncher> {
        IosAuthorizationLauncher(dispatchers = get())
    }

    single<LegacySecureApiKeyStorage> {
        IosLegacySecureApiKeyStorage(dispatchers = get())
    }
}
