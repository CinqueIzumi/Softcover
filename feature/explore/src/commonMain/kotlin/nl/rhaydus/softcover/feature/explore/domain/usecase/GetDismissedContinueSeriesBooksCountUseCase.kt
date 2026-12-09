package nl.rhaydus.softcover.feature.explore.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.feature.explore.domain.repository.ExploreRepository

class GetDismissedContinueSeriesBooksCountUseCase(
    private val exploreRepository: ExploreRepository,
) {
    operator fun invoke(): Flow<Int> = exploreRepository.dismissedContinueSeriesBooksCount
}
