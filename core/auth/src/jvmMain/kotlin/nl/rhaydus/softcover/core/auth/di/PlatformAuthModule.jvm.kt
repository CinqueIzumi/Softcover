package nl.rhaydus.softcover.core.auth.di

import eu.anifantakis.lib.ksafe.KSafe
import eu.anifantakis.lib.ksafe.KSafeConfig
import nl.rhaydus.platform.JvmSecureStorage
import nl.rhaydus.platform.SecureStorage
import nl.rhaydus.softcover.core.auth.domain.launcher.AuthorizationLauncher
import nl.rhaydus.softcover.core.auth.launcher.DesktopAuthorizationLauncher
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformAuthModule: Module = module {
    // KSafe custodies the encryption key in the OS secret store; namespaced so neither its OS-vault
    // key nor its on-disk data file can collide with other apps sharing the same OS user.
    single { KSafe(config = KSafeConfig(appNamespace = "nl.rhaydus.softcover")) }

    single<SecureStorage> {
        JvmSecureStorage(
            ksafe = get(),
            dispatchers = get(),
        )
    }

    single<AuthorizationLauncher> {
        DesktopAuthorizationLauncher(dispatchers = get())
    }
}
