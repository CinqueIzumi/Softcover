package nl.rhaydus.softcover.core.identity.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository

class GetUserIdAsFlowUseCase(
    private val userIdentityRepository: UserIdentityRepository,
) {
    operator fun invoke(): Flow<Int> = userIdentityRepository.observeUserId()
}
