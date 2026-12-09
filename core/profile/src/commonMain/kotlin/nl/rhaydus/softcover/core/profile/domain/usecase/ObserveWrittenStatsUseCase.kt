package nl.rhaydus.softcover.core.profile.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.personal.domain.usecase.ObserveMostQuotedShelvedBookUseCase
import nl.rhaydus.softcover.core.personal.domain.usecase.ObserveQuoteTallyUseCase
import nl.rhaydus.softcover.core.profile.domain.mapper.toInstantWindow
import nl.rhaydus.softcover.core.profile.domain.mapper.toMostQuotedBook
import nl.rhaydus.softcover.core.profile.domain.mapper.toWrittenStats
import nl.rhaydus.softcover.core.profile.domain.model.WrittenStats

class ObserveWrittenStatsUseCase internal constructor(
    private val booksRepository: BooksRepository,
    private val observeQuoteTallyUseCase: ObserveQuoteTallyUseCase,
    private val observeMostQuotedShelvedBookUseCase: ObserveMostQuotedShelvedBookUseCase,
    private val timeZone: TimeZone,
    private val appDispatchers: AppDispatchers,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(range: StatsRange): Flow<WrittenStats> {
        val window = range.toInstantWindow(timeZone = timeZone)

        return combine(
            booksRepository.observeUserBookReviews(),
            observeQuoteTallyUseCase(window = window),
            observeMostQuotedShelvedBookUseCase(window = window),
        ) { reviews, quoteTally, mostQuoted ->
            val stats = toWrittenStats(
                reviews = reviews,
                quoteTally = quoteTally,
                range = range,
            )

            stats to mostQuoted
        }
            .distinctUntilChanged()
            .flatMapLatest { (stats, mostQuoted) ->
                if (mostQuoted == null) return@flatMapLatest flowOf(stats)

                booksRepository
                    .observeBooksByIds(ids = listOf(mostQuoted.bookId))
                    .map { books ->
                        stats.copy(mostQuoted = books.firstOrNull()?.let { mostQuoted.toMostQuotedBook(book = it) })
                    }
            }
            .flowOn(appDispatchers.default)
            .distinctUntilChanged()
    }
}
