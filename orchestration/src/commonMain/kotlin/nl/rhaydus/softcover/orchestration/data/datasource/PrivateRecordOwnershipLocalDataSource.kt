package nl.rhaydus.softcover.orchestration.data.datasource

import nl.rhaydus.softcover.core.database.dao.BookDao
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateRecordOwnershipDao

internal interface PrivateRecordOwnershipLocalDataSource {
    suspend fun hasUnclaimedLegacyRows(): Boolean

    suspend fun claimLegacyRows(userId: Int)

    suspend fun deleteUserRows(userId: Int)

    suspend fun deleteLegacyCopy()
}

internal class PrivateRecordOwnershipLocalDataSourceImpl(
    private val dao: PrivateRecordOwnershipDao,
    private val bookDao: BookDao,
) : PrivateRecordOwnershipLocalDataSource {
    override suspend fun hasUnclaimedLegacyRows(): Boolean = dao.hasUnclaimedLegacyRows()

    override suspend fun claimLegacyRows(userId: Int) {
        dao.claimLegacyRows(userId = userId)
    }

    override suspend fun deleteUserRows(userId: Int) {
        dao.deleteUserRows(userId = userId)
    }

    override suspend fun deleteLegacyCopy() {
        bookDao.deleteLegacyPrivateRecords()
    }
}
