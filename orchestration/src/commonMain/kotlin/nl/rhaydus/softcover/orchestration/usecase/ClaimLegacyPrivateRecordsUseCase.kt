package nl.rhaydus.softcover.orchestration.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.orchestration.domain.repository.PrivateRecordOwnershipRepository

internal class ClaimLegacyPrivateRecordsUseCase(
    private val repository: PrivateRecordOwnershipRepository,
) {
    suspend operator fun invoke(userId: Int): Result<Unit> = runCatchingLogged {
        repository.claimLegacyRows(userId = userId)
    }
}
