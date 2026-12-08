package nl.rhaydus.softcover.orchestration.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.domain.account.RefreshLibraryUseCase
import nl.rhaydus.softcover.core.domain.model.RefreshScope
import nl.rhaydus.softcover.core.domain.model.UserBookStatus

/**
 * Start-up library refresh. Covers only Currently Reading and Paused, because a full refetch of a
 * large library exhausts the API's per-minute budget.
 */
internal class RefreshLibraryOnStartUseCase(
    private val refreshLibraryUseCase: RefreshLibraryUseCase,
) {
    suspend operator fun invoke(): Result<Unit> = runCatchingLogged {
        refreshLibraryUseCase(scope = ACTIVE_SCOPE).getOrThrow()
    }

    private companion object {
        val ACTIVE_SCOPE = RefreshScope.ByStatuses(
            statuses = setOf(UserBookStatus.CURRENTLY_READING, UserBookStatus.PAUSED),
        )
    }
}
