package nl.rhaydus.softcover.core.corpus.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.corpus.domain.repository.RecommendersRepository

class DeleteRecommenderUseCase(
    private val repository: RecommendersRepository,
) {
    suspend operator fun invoke(id: Long): Result<Unit> = runCatchingLogged {
        repository.delete(id = id)
    }
}
