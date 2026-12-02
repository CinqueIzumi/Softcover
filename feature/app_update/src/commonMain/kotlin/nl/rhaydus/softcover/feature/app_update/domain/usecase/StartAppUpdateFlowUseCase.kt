package nl.rhaydus.softcover.feature.app_update.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.feature.app_update.domain.model.AppUpdateConfirmation
import nl.rhaydus.softcover.feature.app_update.domain.repository.AppUpdateRepository

class StartAppUpdateFlowUseCase(private val appUpdateRepository: AppUpdateRepository) {
    suspend operator fun invoke(): Result<AppUpdateConfirmation?> = runCatchingLogged(
        context = "Failed to start the app update",
    ) {
        appUpdateRepository.startUpdate()
    }
}
