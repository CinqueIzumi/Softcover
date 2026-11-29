package nl.rhaydus.softcover.core.corpus.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.corpus.domain.repository.RecommendersRepository
import nl.rhaydus.softcover.core.domain.model.BookRecommendation

class ObserveRecommenderBookRecommendationsUseCase(
    private val repository: RecommendersRepository,
) {
    operator fun invoke(id: Long): Flow<List<BookRecommendation>> = repository.observeForRecommender(id = id)
}
