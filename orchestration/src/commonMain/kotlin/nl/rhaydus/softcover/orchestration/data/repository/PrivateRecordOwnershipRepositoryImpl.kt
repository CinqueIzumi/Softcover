package nl.rhaydus.softcover.orchestration.data.repository

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nl.rhaydus.softcover.orchestration.data.datasource.PrivateRecordOwnershipLocalDataSource
import nl.rhaydus.softcover.orchestration.domain.repository.PrivateRecordOwnershipRepository

internal class PrivateRecordOwnershipRepositoryImpl(
    private val localDataSource: PrivateRecordOwnershipLocalDataSource,
) : PrivateRecordOwnershipRepository {
    private val ownershipMutex = Mutex()

    override suspend fun claimLegacyRows(userId: Int) {
        if (userId <= 0) return

        ownershipMutex.withLock {
            if (localDataSource.hasUnclaimedLegacyRows()) {
                localDataSource.claimLegacyRows(userId = userId)
            }
        }
    }

    override suspend fun deleteUserRecords(userId: Int) {
        ownershipMutex.withLock {
            localDataSource.deleteUserRows(userId = userId)
            localDataSource.deleteLegacyCopy()
        }
    }
}
