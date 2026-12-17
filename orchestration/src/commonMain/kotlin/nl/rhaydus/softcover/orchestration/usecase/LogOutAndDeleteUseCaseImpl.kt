package nl.rhaydus.softcover.orchestration.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.domain.account.LogOutAndDeleteUseCase
import nl.rhaydus.softcover.core.domain.account.ResetUserDataUseCase
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import nl.rhaydus.softcover.orchestration.domain.repository.PrivateRecordOwnershipRepository

internal class LogOutAndDeleteUseCaseImpl(
    private val userIdentityRepository: UserIdentityRepository,
    private val privateRecordOwnershipRepository: PrivateRecordOwnershipRepository,
    private val resetUserDataUseCase: ResetUserDataUseCase,
) : LogOutAndDeleteUseCase {
    override suspend operator fun invoke(): Result<Unit> = runCatchingLogged {
        val userId = userIdentityRepository.getActiveUserIdOrNull()

        if (userId != null) {
            privateRecordOwnershipRepository.deleteUserRecords(userId = userId)
        }

        resetUserDataUseCase().getOrThrow()
    }
}
