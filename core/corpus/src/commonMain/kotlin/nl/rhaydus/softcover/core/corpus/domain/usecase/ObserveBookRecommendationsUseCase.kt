package nl.rhaydus.softcover.core.corpus.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.corpus.domain.repository.RecommendersRepository
import nl.rhaydus.softcover.core.domain.model.BookRecommendation

class ObserveBookRecommendationsUseCase(
    private val repository: RecommendersRepository,
) {
    operator fun invoke(bookId: Int): Flow<List<BookRecommendation>> = repository.observeForBook(bookId = bookId)
}
