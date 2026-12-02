package nl.rhaydus.softcover.core.corpus.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.corpus.domain.repository.RecommendersRepository
import nl.rhaydus.softcover.core.domain.model.Recommender

class ObserveRecommenderUseCase(
    private val repository: RecommendersRepository,
) {
    operator fun invoke(id: Long): Flow<Recommender?> = repository.observe(id = id)
}
