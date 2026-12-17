package nl.rhaydus.softcover.core.identity.domain.repository

import kotlinx.coroutines.flow.Flow

interface UserIdentityRepository {
    fun observeUserId(): Flow<Int>

    fun observeActiveUserId(): Flow<Int?>

    suspend fun getActiveUserIdOrNull(): Int?

    suspend fun requireActiveUserId(): Int
}
