package nl.rhaydus.softcover.core.profile.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveAllBookMoodsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveAllBookTraitsUseCase
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.profile.domain.mapper.toRatingsAgainstTraits
import nl.rhaydus.softcover.core.profile.domain.model.RatingsAgainstTraits

class ObserveRatingsAgainstTraitsUseCase internal constructor(
    private val booksRepository: BooksRepository,
    private val observeAllBookTraitsUseCase: ObserveAllBookTraitsUseCase,
    private val observeAllBookMoodsUseCase: ObserveAllBookMoodsUseCase,
    private val appDispatchers: AppDispatchers,
) {
    operator fun invoke(range: StatsRange): Flow<RatingsAgainstTraits> = combine(
        booksRepository.observeStatsBooks(statuses = setOf(BookStatus.Read)),
        observeAllBookTraitsUseCase(),
        observeAllBookMoodsUseCase(),
    ) { books, traitsByBookId, moodsByBookId ->
        books.toRatingsAgainstTraits(
            range = range,
            traitsByBookId = traitsByBookId,
            moodsByBookId = moodsByBookId,
        )
    }
        .flowOn(appDispatchers.default)
        .distinctUntilChanged()
}
