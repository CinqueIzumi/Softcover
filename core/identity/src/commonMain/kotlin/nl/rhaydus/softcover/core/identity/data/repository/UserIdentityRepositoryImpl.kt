package nl.rhaydus.softcover.core.identity.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.domain.exception.NoUserIdFoundException
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository

internal class UserIdentityRepositoryImpl(
    private val settingsRepository: SettingsRepository,
) : UserIdentityRepository {
    override fun observeUserId(): Flow<Int> = settingsRepository.getUserId()

    override fun observeActiveUserId(): Flow<Int?> = settingsRepository.getUserId()
        .map { userId -> userId.takeIf { it > 0 } }
        .distinctUntilChanged()

    override suspend fun getActiveUserIdOrNull(): Int? = observeActiveUserId().firstOrNull()

    override suspend fun requireActiveUserId(): Int = getActiveUserIdOrNull() ?: throw NoUserIdFoundException()
}
