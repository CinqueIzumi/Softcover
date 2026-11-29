package nl.rhaydus.softcover.core.corpus.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.corpus.domain.repository.RecommendersRepository
import nl.rhaydus.softcover.core.domain.model.NewRecommender
import nl.rhaydus.softcover.core.domain.model.RecommendationPick

class SaveBookRecommendationsUseCase(
    private val repository: RecommendersRepository,
) {
    suspend operator fun invoke(
        bookId: Int,
        picks: List<RecommendationPick>,
        unpickedPeople: List<NewRecommender>,
    ): Result<Unit> = runCatchingLogged {
        repository.saveForBook(
            bookId = bookId,
            picks = picks,
            unpickedPeople = unpickedPeople,
        )
    }
}
