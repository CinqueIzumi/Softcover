package nl.rhaydus.softcover.feature.app_update.domain.repository

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.domain.model.AppUpdateState
import nl.rhaydus.softcover.feature.app_update.domain.model.AppUpdateConfirmation

interface AppUpdateRepository {
    val updateState: Flow<AppUpdateState>

    suspend fun checkForUpdate()

    suspend fun startUpdate(): AppUpdateConfirmation?

    fun completeUpdate()
}
