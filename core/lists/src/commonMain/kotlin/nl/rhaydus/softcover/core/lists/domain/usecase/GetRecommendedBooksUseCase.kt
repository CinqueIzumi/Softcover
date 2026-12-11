package nl.rhaydus.softcover.core.lists.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveSystemVibeBooksUseCase
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.SystemVibe
import nl.rhaydus.softcover.core.lists.domain.repository.HiddenRecommendationsRepository

/**
 * The books on a [SystemVibe] in rank order, minus anything the reader owns ([observeOwnedBookIds]) or has
 * hidden ([hiddenRecommendationsRepository]).
 * The cache holds more than a caller shows, so shelving or hiding a book backfills the list rather than
 * shrinking it.
 */
class GetRecommendedBooksUseCase internal constructor(
    private val observeSystemVibeBooks: ObserveSystemVibeBooksUseCase,
    private val observeOwnedBookIds: ObserveOwnedBookIdsUseCase,
    private val hiddenRecommendationsRepository: HiddenRecommendationsRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(
        vibe: SystemVibe,
        limit: Int,
        excludedBookIds: Set<Int>,
    ): Flow<List<Book>> = observeSystemVibeBooks(vibe = vibe).flatMapLatest { vibeBooks ->
        if (vibeBooks.isEmpty()) return@flatMapLatest flowOf(emptyList())

        val vibeBookIds = vibeBooks.map { it.id }

        combine(
            observeOwnedBookIds(ids = vibeBookIds),
            hiddenRecommendationsRepository.observeHiddenBookIdsAmong(ids = vibeBookIds),
        ) { ownedBookIds, hiddenBookIds ->
            vibeBooks
                .filterNot { book ->
                    book.id in ownedBookIds || book.id in hiddenBookIds || book.id in excludedBookIds
                }
                .take(limit)
        }
    }
}
