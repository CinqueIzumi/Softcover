package nl.rhaydus.softcover.orchestration.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.domain.account.InitializeUserIdAndBooksUseCase
import nl.rhaydus.softcover.core.domain.account.RefreshLibraryUseCase
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository

internal class InitializeUserIdAndBooksUseCaseImpl(
    private val settingsRepository: SettingsRepository,
    private val claimLegacyPrivateRecordsUseCase: ClaimLegacyPrivateRecordsUseCase,
    private val refreshLibraryUseCase: RefreshLibraryUseCase,
) : InitializeUserIdAndBooksUseCase {
    override suspend operator fun invoke(): Result<Unit> = runCatchingLogged {
        val userId: Int = settingsRepository.getUserIdFromBackend()

        claimLegacyPrivateRecordsUseCase(userId = userId)

        settingsRepository.updateUserId(id = userId)

        refreshLibraryUseCase().getOrThrow()
    }
}
