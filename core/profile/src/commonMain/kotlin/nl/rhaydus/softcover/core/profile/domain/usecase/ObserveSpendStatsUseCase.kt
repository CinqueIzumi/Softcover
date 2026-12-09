package nl.rhaydus.softcover.core.profile.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.datetime.TimeZone
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveProgressUpdatesUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveAllBookCopiesUseCase
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.profile.domain.mapper.readInRange
import nl.rhaydus.softcover.core.profile.domain.mapper.toSpendStats
import nl.rhaydus.softcover.core.profile.domain.model.SpendStats

class ObserveSpendStatsUseCase internal constructor(
    private val booksRepository: BooksRepository,
    private val observeProgressUpdatesUseCase: ObserveProgressUpdatesUseCase,
    private val observeAllBookCopiesUseCase: ObserveAllBookCopiesUseCase,
    private val appDispatchers: AppDispatchers,
    private val timeZone: TimeZone,
) {
    operator fun invoke(range: StatsRange): Flow<SpendStats> = combine(
        observeBooksWithProgress(
            booksRepository = booksRepository,
            observeProgressUpdatesUseCase = observeProgressUpdatesUseCase,
        ),
        observeAllBookCopiesUseCase(),
    ) { (books, updates), copiesByBookId ->
        books
            .readInRange(
                range = range,
                updates = updates,
                timeZone = timeZone,
            )
            .toSpendStats(copiesByBookId)
    }
        .flowOn(appDispatchers.default)
        .distinctUntilChanged()
}
