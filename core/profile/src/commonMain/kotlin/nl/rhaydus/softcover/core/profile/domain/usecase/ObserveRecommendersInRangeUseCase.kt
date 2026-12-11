package nl.rhaydus.softcover.core.profile.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.datetime.TimeZone
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveProgressUpdatesUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveAllBookRecommendationsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommendersUseCase
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.profile.domain.mapper.toRecommendersInRange
import nl.rhaydus.softcover.core.profile.domain.model.RecommendersInRange

class ObserveRecommendersInRangeUseCase internal constructor(
    private val booksRepository: BooksRepository,
    private val observeProgressUpdatesUseCase: ObserveProgressUpdatesUseCase,
    private val observeAllBookRecommendationsUseCase: ObserveAllBookRecommendationsUseCase,
    private val observeRecommendersUseCase: ObserveRecommendersUseCase,
    private val appDispatchers: AppDispatchers,
    private val timeZone: TimeZone,
) {
    operator fun invoke(range: StatsRange): Flow<RecommendersInRange> = combine(
        booksRepository.observeReadHistories(),
        observeProgressUpdatesUseCase(),
        observeAllBookRecommendationsUseCase(),
        observeRecommendersUseCase(),
    ) { histories, updates, recommendations, recommenders ->
        toRecommendersInRange(
            histories = histories,
            updates = updates,
            recommendations = recommendations,
            recommenders = recommenders,
            range = range,
            timeZone = timeZone,
        )
    }
        .flowOn(appDispatchers.default)
        .distinctUntilChanged()
}
