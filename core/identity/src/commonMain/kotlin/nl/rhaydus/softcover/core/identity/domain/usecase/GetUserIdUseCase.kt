package nl.rhaydus.softcover.core.identity.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository

class GetUserIdUseCase(
    private val userIdentityRepository: UserIdentityRepository,
) {
    suspend operator fun invoke(): Result<Int> = runCatchingLogged {
        userIdentityRepository.requireActiveUserId()
    }
}
