package nl.rhaydus.softcover.core.preferences.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository

class SetOnHoldFoldedUseCase(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(folded: Boolean): Result<Unit> = runCatchingLogged {
        settingsRepository.setOnHoldFolded(folded = folded)
    }
}
