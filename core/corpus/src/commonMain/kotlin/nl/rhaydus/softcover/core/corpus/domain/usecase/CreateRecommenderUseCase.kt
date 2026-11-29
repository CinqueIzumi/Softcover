package nl.rhaydus.softcover.core.corpus.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.corpus.domain.repository.RecommendersRepository
import nl.rhaydus.softcover.core.domain.model.NewRecommender

class CreateRecommenderUseCase(
    private val repository: RecommendersRepository,
) {
    suspend operator fun invoke(person: NewRecommender): Result<Unit> = runCatchingLogged {
        repository.create(person = person)
    }
}
