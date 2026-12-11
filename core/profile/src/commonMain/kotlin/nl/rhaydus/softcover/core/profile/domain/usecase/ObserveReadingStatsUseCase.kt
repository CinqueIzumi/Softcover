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
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveUserTagsByBookUseCase
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.profile.domain.mapper.renderedBookIds
import nl.rhaydus.softcover.core.profile.domain.mapper.toReadingStats
import nl.rhaydus.softcover.core.profile.domain.model.ReadingStats

class ObserveReadingStatsUseCase internal constructor(
    private val booksRepository: BooksRepository,
    private val observeUserTagsByBookUseCase: ObserveUserTagsByBookUseCase,
    private val appDispatchers: AppDispatchers,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(range: StatsRange): Flow<ReadingStats> = combine(
        booksRepository.observeStatsBooks(statuses = setOf(BookStatus.Read)),
        observeUserTagsByBookUseCase(),
    ) { books, userTagsByBookId -> books to userTagsByBookId }
        .flatMapLatest { (books, userTagsByBookId) ->
            booksRepository
                .observeBooksByIds(ids = books.renderedBookIds(range))
                .map { rendered ->
                    books.toReadingStats(
                        range = range,
                        userTagsByBookId = userTagsByBookId,
                        booksById = rendered.associateBy { it.id },
                    )
                }
        }
        .flowOn(appDispatchers.default)
        .distinctUntilChanged()
}
