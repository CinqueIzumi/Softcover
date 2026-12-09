package nl.rhaydus.softcover.core.profile.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommenderBookRecommendationsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommenderUseCase
import nl.rhaydus.softcover.core.profile.domain.mapper.toLibraryPicks
import nl.rhaydus.softcover.core.profile.domain.mapper.toRecommenderPage
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderPage

class ObserveRecommenderPageUseCase internal constructor(
    private val observeRecommenderUseCase: ObserveRecommenderUseCase,
    private val observeRecommenderBookRecommendationsUseCase: ObserveRecommenderBookRecommendationsUseCase,
    private val booksRepository: BooksRepository,
    private val appDispatchers: AppDispatchers,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(id: Long): Flow<RecommenderPage?> {
        val picks = observeRecommenderBookRecommendationsUseCase(id).flatMapLatest { recommendations ->
            booksRepository
                .observeBooksByIds(ids = recommendations.map { it.bookId }.distinct())
                .map { books -> recommendations.toLibraryPicks(books = books) }
        }

        return combine(
            observeRecommenderUseCase(id),
            picks,
        ) { recommender, libraryPicks ->
            recommender?.let {
                toRecommenderPage(
                    recommender = it,
                    picks = libraryPicks,
                )
            }
        }
            .flowOn(appDispatchers.default)
            .distinctUntilChanged()
    }
}
