package nl.rhaydus.softcover.orchestration.domain.repository

internal interface PrivateRecordOwnershipRepository {
    suspend fun claimLegacyRows(userId: Int)

    suspend fun deleteUserRecords(userId: Int)
}
