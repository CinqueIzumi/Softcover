package nl.rhaydus.softcover.orchestration.usecase

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import nl.rhaydus.common.AppLog
import nl.rhaydus.common.runCatchingCancellable
import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.auth.domain.repository.CredentialRepository
import nl.rhaydus.softcover.core.auth.domain.usecase.AuthorizeWithHardcoverUseCase
import nl.rhaydus.softcover.core.domain.account.ReAuthOutcome
import nl.rhaydus.softcover.core.domain.account.ReAuthenticateUseCase
import nl.rhaydus.softcover.core.domain.account.RefreshLibraryUseCase
import nl.rhaydus.softcover.core.domain.auth.Credential
import nl.rhaydus.softcover.core.domain.exception.RetryableSyncException
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository
import nl.rhaydus.softcover.core.profile.domain.repository.ProfileRepository
import nl.rhaydus.softcover.core.profile.domain.usecase.RefreshUserProfileStatsUseCase

internal class ReAuthenticateUseCaseImpl(
    private val settingsRepository: SettingsRepository,
    private val credentialRepository: CredentialRepository,
    private val profileRepository: ProfileRepository,
    private val authorizeWithHardcoverUseCase: AuthorizeWithHardcoverUseCase,
    private val refreshLibraryUseCase: RefreshLibraryUseCase,
    private val refreshUserProfileStatsUseCase: RefreshUserProfileStatsUseCase,
) : ReAuthenticateUseCase {
    private var uncheckedSignIn: UncheckedSignIn? = null

    override suspend operator fun invoke(): Result<ReAuthOutcome> = runCatchingLogged {
        val previousUserId = settingsRepository.getUserId().firstOrNull()

        val unchecked = uncheckedSignIn

        uncheckedSignIn = null

        if (unchecked != null && unchecked.userId != previousUserId) {
            revokeUnkept(credential = unchecked.credential)
        }

        val credential = unchecked?.credential?.takeIf { unchecked.userId == previousUserId }
            ?: authorizeWithHardcoverUseCase().getOrThrow()
            ?: return@runCatchingLogged ReAuthOutcome.NotFinished

        val newUserId = try {
            runCatchingCancellable {
                settingsRepository.getUserIdForAccessToken(accessToken = credential.accessToken)
            }
                .onFailure { error ->
                    if (error is RetryableSyncException) {
                        uncheckedSignIn = UncheckedSignIn(
                            credential = credential,
                            userId = previousUserId,
                        )
                    } else {
                        revokeUnkept(credential = credential)
                    }
                }
                .getOrThrow()
        } catch (cancellation: CancellationException) {
            revokeUnkept(credential = credential)

            throw cancellation
        }

        if (newUserId != previousUserId) {
            revokeUnkept(credential = credential)

            val expectedUsername = profileRepository
                .observeUserProfileData()
                .firstOrNull()
                ?.username
                ?.takeIf { it.isNotBlank() }

            return@runCatchingLogged ReAuthOutcome.DifferentAccount(expectedUsername = expectedUsername)
        }

        credentialRepository.save(credential = credential)

        // Both refreshes are secondary: a transient failure must not fail an otherwise-valid re-auth and
        // re-show the dialog, and both fill in on the next load. Their results are dropped because each use
        // case already logs its own failure.
        refreshLibraryUseCase()

        refreshUserProfileStatsUseCase()

        ReAuthOutcome.SignedIn
    }

    private suspend fun revokeUnkept(credential: Credential.OAuth) {
        withContext(NonCancellable) {
            runCatchingCancellable { credentialRepository.revoke(credential = credential) }
                .onFailure { error ->
                    AppLog.e(
                        error,
                        "Failed to revoke the Hardcover sign-in that was not kept",
                    )
                }
        }
    }

    private data class UncheckedSignIn(
        val credential: Credential.OAuth,
        val userId: Int?,
    )
}
