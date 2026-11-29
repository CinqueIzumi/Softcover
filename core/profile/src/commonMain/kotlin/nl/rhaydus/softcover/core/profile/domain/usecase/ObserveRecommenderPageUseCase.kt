package nl.rhaydus.softcover.core.profile.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.usecase.GetAllUserBooksUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommenderBookRecommendationsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommenderUseCase
import nl.rhaydus.softcover.core.profile.domain.mapper.toLibraryPicks
import nl.rhaydus.softcover.core.profile.domain.mapper.toRecommenderPage
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderPage

class ObserveRecommenderPageUseCase internal constructor(
    private val observeRecommenderUseCase: ObserveRecommenderUseCase,
    private val observeRecommenderBookRecommendationsUseCase: ObserveRecommenderBookRecommendationsUseCase,
    private val getAllUserBooksUseCase: GetAllUserBooksUseCase,
    private val appDispatchers: AppDispatchers,
) {
    operator fun invoke(id: Long): Flow<RecommenderPage?> = combine(
        observeRecommenderUseCase(id),
        observeRecommenderBookRecommendationsUseCase(id),
        getAllUserBooksUseCase(),
    ) { recommender, recommendations, books ->
        recommender?.let {
            toRecommenderPage(
                recommender = it,
                picks = recommendations.toLibraryPicks(books = books),
            )
        }
    }
        .flowOn(appDispatchers.default)
        .distinctUntilChanged()
}
