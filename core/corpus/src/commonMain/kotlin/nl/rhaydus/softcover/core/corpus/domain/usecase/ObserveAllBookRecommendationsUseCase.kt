package nl.rhaydus.softcover.core.corpus.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.corpus.domain.repository.RecommendersRepository
import nl.rhaydus.softcover.core.domain.model.BookRecommendation

class ObserveAllBookRecommendationsUseCase(
    private val repository: RecommendersRepository,
) {
    operator fun invoke(): Flow<List<BookRecommendation>> = repository.observeAllBookRecommendations()
}
