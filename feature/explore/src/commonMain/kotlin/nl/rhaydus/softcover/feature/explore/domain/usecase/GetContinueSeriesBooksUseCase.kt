package nl.rhaydus.softcover.feature.explore.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest
import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.feature.explore.domain.model.SeriesContinuationSeed
import nl.rhaydus.softcover.feature.explore.domain.model.SeriesSuggestion
import nl.rhaydus.softcover.feature.explore.domain.repository.ExploreRepository

private const val SEED_LIMIT = 20

class GetContinueSeriesBooksUseCase(
    private val booksRepository: BooksRepository,
    private val exploreRepository: ExploreRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<List<SeriesSuggestion>> {
        val suggestions = combine(
            exploreRepository.observeContinueSeriesSeeds(limit = SEED_LIMIT),
            booksRepository.observeUnfetchedUserBookCount(),
        ) { seeds, unfetchedCount ->
            if (unfetchedCount > 0) emptyList() else seeds
        }
            .distinctUntilChanged()
            .mapLatest { seeds -> fetchNextBooks(seeds = seeds) }

        return suggestions.flatMapLatest { next ->
            if (next.isEmpty()) return@flatMapLatest flowOf(emptyList())

            val bookIds = next.map { it.book.id }

            combine(
                booksRepository.observeBookIdsWithStatusAmong(
                    ids = bookIds,
                    statuses = SETTLED_STATUSES,
                ),
                exploreRepository.observeDismissedContinueSeriesBookIdsAmong(bookIds = bookIds),
                exploreRepository.observeDismissedContinueSeriesIdsAmong(
                    seriesIds = next.map { it.membership.series.id },
                ),
            ) { settledBookIds, dismissedBookIds, dismissedSeriesIds ->
                next.filter { suggestion ->
                    suggestion.book.id !in dismissedBookIds &&
                        suggestion.book.id !in settledBookIds &&
                        suggestion.membership.series.id !in dismissedSeriesIds
                }
            }
        }
    }

    private suspend fun fetchNextBooks(seeds: List<SeriesContinuationSeed>): List<SeriesSuggestion> = runCatchingLogged {
        exploreRepository.fetchNextBooksInSeries(seeds = seeds)
    }.getOrNull().orEmpty()

    private companion object {
        val SETTLED_STATUSES = setOf(
            BookStatus.Reading,
            BookStatus.Paused,
            BookStatus.Read,
            BookStatus.DidNotFinish,
        )
    }
}
