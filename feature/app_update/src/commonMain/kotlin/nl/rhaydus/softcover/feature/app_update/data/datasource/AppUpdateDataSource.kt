package nl.rhaydus.softcover.feature.app_update.data.datasource

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.domain.model.AppUpdateState
import nl.rhaydus.softcover.feature.app_update.domain.model.AppUpdateConfirmation

interface AppUpdateDataSource {
    val updateState: Flow<AppUpdateState>

    suspend fun checkForUpdate()

    /**
     * Starts the update. A non-null result is a platform prompt the caller must still show for the
     * update to proceed; null means nothing is left to confirm.
     */
    suspend fun startUpdate(): AppUpdateConfirmation?

    fun completeUpdate()
}
