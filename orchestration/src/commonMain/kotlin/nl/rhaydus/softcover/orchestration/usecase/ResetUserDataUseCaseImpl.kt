package nl.rhaydus.softcover.orchestration.usecase

import kotlinx.coroutines.flow.firstOrNull
import nl.rhaydus.common.AppLog
import nl.rhaydus.common.runCatchingCancellable
import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.platform.NetworkAvailabilityProvider
import nl.rhaydus.softcover.core.auth.domain.repository.CredentialRepository
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.account.ResetUserDataUseCase
import nl.rhaydus.softcover.core.domain.cache.NetworkCacheCleaner
import nl.rhaydus.softcover.core.personal.domain.repository.ReadingSessionRepository
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository
import nl.rhaydus.softcover.core.profile.domain.repository.ProfileRepository

internal class ResetUserDataUseCaseImpl(
    private val settingsRepository: SettingsRepository,
    private val credentialRepository: CredentialRepository,
    private val booksRepository: BooksRepository,
    private val profileRepository: ProfileRepository,
    private val readingSessionRepository: ReadingSessionRepository,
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

            // The user's private records deliberately survive sign-out; only an active reading session is discarded.
            credentialRepository.clear()

            booksRepository.removeAllBooks()

            profileRepository.clearProfileCache()

            readingSessionRepository.observeActive().firstOrNull()?.let { session ->
                readingSessionRepository.delete(id = session.id)
            }

            settingsRepository.resetAllSettings()

            networkCacheCleaner.clearAll()
        }
    }
}
