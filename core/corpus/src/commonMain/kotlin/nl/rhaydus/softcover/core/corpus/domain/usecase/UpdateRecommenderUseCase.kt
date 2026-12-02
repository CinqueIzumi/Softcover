package nl.rhaydus.softcover.core.corpus.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.corpus.domain.repository.RecommendersRepository
import nl.rhaydus.softcover.core.domain.model.Recommender

class UpdateRecommenderUseCase(
    private val repository: RecommendersRepository,
) {
    suspend operator fun invoke(recommender: Recommender): Result<Unit> = runCatchingLogged {
        repository.update(recommender = recommender)
    }
}
