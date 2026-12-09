package nl.rhaydus.softcover.core.corpus.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.corpus.domain.repository.RecommendersRepository

class ObserveLibraryRecommendationCountsUseCase(
    private val repository: RecommendersRepository,
) {
    operator fun invoke(): Flow<Map<Long, Int>> = repository.observeLibraryRecommendationCounts()
}
