package nl.rhaydus.softcover.core.lists.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import nl.rhaydus.common.AppLog
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveSystemVibeAwaitingGenerationUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveSystemVibeDetailsUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveSystemVibeFetchedAtUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.RefreshSystemVibeBooksUseCase
import nl.rhaydus.softcover.core.domain.model.SystemVibe
import nl.rhaydus.softcover.core.lists.domain.model.RecommendedFeed
import kotlin.time.Duration.Companion.hours

/**
 * Cached feed of one vibe. Collecting also refreshes the vibe when its cache is older than [MAX_AGE]; the refresh
 * is never awaited, so cached books are emitted straight away.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveSystemVibeFeedUseCase internal constructor(
    private val getRecommendedBooks: GetRecommendedBooksUseCase,
    private val observeSystemVibeFetchedAt: ObserveSystemVibeFetchedAtUseCase,
    private val observeSystemVibeAwaitingGeneration: ObserveSystemVibeAwaitingGenerationUseCase,
    private val observeSystemVibeDetails: ObserveSystemVibeDetailsUseCase,
    private val refreshSystemVibeBooks: RefreshSystemVibeBooksUseCase,
) {
    operator fun invoke(
        vibe: SystemVibe,
        limit: Int,
        excludedBookIds: Flow<Set<Int>>,
    ): Flow<RecommendedFeed> = channelFlow {
        val hadCache = observeSystemVibeFetchedAt(vibe = vibe).firstOrNull() != null
        val refreshSettled = MutableStateFlow(value = false)

        launch {
            refreshSystemVibeBooks(
                vibe = vibe,
                maxAge = MAX_AGE,
            ).onFailure { error ->
                AppLog.e(
                    error,
                    "Failed to fetch $vibe books",
                )
            }

            refreshSettled.value = true
        }

        val feeds = combine(
            refreshSettled,
            observeSystemVibeAwaitingGeneration(vibe = vibe),
            excludedBookIds,
            ::Triple,
        ).flatMapLatest { (settled, awaitingGeneration, excluded) ->
            getRecommendedBooks(
                vibe = vibe,
                limit = limit,
                excludedBookIds = excluded,
            ).map { books ->
                val isLoading = books.isEmpty() && hadCache.not() && settled.not()

                RecommendedFeed(
                    books = books,
                    isLoading = isLoading,
                    isPreparing = books.isEmpty() && isLoading.not() && awaitingGeneration,
                    details = null,
                )
            }
        }

        combine(
            feeds,
            observeSystemVibeDetails(vibe = vibe),
        ) { feed, details ->
            feed.copy(details = details)
        }.collect { feed ->
            send(feed)
        }
    }

    private companion object {
        val MAX_AGE = 1.hours
    }
}
