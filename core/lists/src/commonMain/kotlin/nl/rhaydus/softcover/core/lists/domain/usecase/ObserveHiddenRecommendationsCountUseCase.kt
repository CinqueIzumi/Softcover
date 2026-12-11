package nl.rhaydus.softcover.core.lists.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.lists.domain.repository.HiddenRecommendationsRepository

class ObserveHiddenRecommendationsCountUseCase(
    private val hiddenRecommendationsRepository: HiddenRecommendationsRepository,
) {
    operator fun invoke(): Flow<Int> = hiddenRecommendationsRepository.hiddenRecommendationsCount
}
