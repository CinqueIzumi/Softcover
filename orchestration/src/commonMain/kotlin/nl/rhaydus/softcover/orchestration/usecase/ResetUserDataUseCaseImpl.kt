package nl.rhaydus.softcover.orchestration.usecase

import nl.rhaydus.common.AppLog
import nl.rhaydus.common.runCatchingCancellable
import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.platform.NetworkAvailabilityProvider
import nl.rhaydus.softcover.core.auth.domain.repository.CredentialRepository
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.account.ResetUserDataUseCase
import nl.rhaydus.softcover.core.domain.cache.NetworkCacheCleaner
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository
import nl.rhaydus.softcover.core.profile.domain.repository.ProfileRepository

internal class ResetUserDataUseCaseImpl(
    private val settingsRepository: SettingsRepository,
    private val credentialRepository: CredentialRepository,
    private val booksRepository: BooksRepository,
    private val profileRepository: ProfileRepository,
    private val networkCacheCleaner: NetworkCacheCleaner,
    private val networkAvailabilityProvider: NetworkAvailabilityProvider,
) : ResetUserDataUseCase {
    override suspend operator fun invoke(): Result<Unit> {
        return runCatchingLogged {
            if (networkAvailabilityProvider.isOnline.value) {
                runCatchingCancellable { credentialRepository.revoke() }
                    .onFailure { error ->
                        AppLog.e(
                            error,
                            "Failed to revoke the Hardcover sign-in before logging out",
                        )
                    }
            }

            // Full factory reset: secure-storage token, the entire local database + cover files, the
            // cached profile, every app setting (resetAllSettings restores userId to its -1
            // unauthenticated default), and the network response cache.
            credentialRepository.clear()

            booksRepository.removeAllBooks()

            profileRepository.clearProfileCache()

            settingsRepository.resetAllSettings()

            networkCacheCleaner.clearAll()
        }
    }
}
