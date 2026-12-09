package nl.rhaydus.softcover.core.profile.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveAllBookRecommendationsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommendersUseCase
import nl.rhaydus.softcover.core.profile.domain.mapper.toRecommenderStandings
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderStanding

class ObserveRecommenderStandingsUseCase internal constructor(
    private val booksRepository: BooksRepository,
    private val observeAllBookRecommendationsUseCase: ObserveAllBookRecommendationsUseCase,
    private val observeRecommendersUseCase: ObserveRecommendersUseCase,
    private val appDispatchers: AppDispatchers,
) {
    operator fun invoke(): Flow<List<RecommenderStanding>> = combine(
        booksRepository.observeReadHistories(),
        observeAllBookRecommendationsUseCase(),
        observeRecommendersUseCase(),
    ) { histories, recommendations, recommenders ->
        toRecommenderStandings(
            recommenders = recommenders,
            recommendations = recommendations,
            histories = histories,
        )
    }
        .flowOn(appDispatchers.default)
        .distinctUntilChanged()
}
