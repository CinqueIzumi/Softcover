package nl.rhaydus.softcover.core.lists.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import nl.rhaydus.softcover.core.domain.model.SystemVibe
import nl.rhaydus.softcover.core.lists.domain.model.RecommendedRails

/**
 * Top Picks and Recommendations rails. Top Picks win: Recommendations leave out only the books Top Picks shows, after
 * its filtering and limit, not the whole Top Picks vibe. Nothing is emitted until Top Picks has finished loading, so
 * Recommendations never shows a book Top Picks is about to claim.
 */
class ObserveRecommendedRailsUseCase internal constructor(
    private val observeSystemVibeFeed: ObserveSystemVibeFeedUseCase,
) {
    operator fun invoke(limit: Int): Flow<RecommendedRails> = channelFlow {
        val topPicks = observeSystemVibeFeed(
            vibe = SystemVibe.TopPicks,
            limit = limit,
            excludedBookIds = flowOf(emptySet()),
        ).shareIn(
            scope = this,
            started = SharingStarted.Eagerly,
            replay = 1,
        )

        val shownTopPickIds = topPicks
            .filterNot { feed -> feed.isLoading }
            .map { feed -> feed.books.mapTo(mutableSetOf()) { book -> book.id } }
            .distinctUntilChanged()

        combine(
            topPicks,
            observeSystemVibeFeed(
                vibe = SystemVibe.Recommendations,
                limit = limit,
                excludedBookIds = shownTopPickIds,
            ),
            ::RecommendedRails,
        ).collect { rails ->
            send(rails)
        }
    }.distinctUntilChanged()
}
