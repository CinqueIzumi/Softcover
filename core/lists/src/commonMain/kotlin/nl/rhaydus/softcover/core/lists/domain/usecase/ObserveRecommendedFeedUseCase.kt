package nl.rhaydus.softcover.core.lists.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import nl.rhaydus.softcover.core.domain.model.SystemVibe
import nl.rhaydus.softcover.core.lists.domain.model.RecommendedFeed

/**
 * Recommendations win; Top Picks fill in only when Recommendations leave nothing after the owned filter.
 */
class ObserveRecommendedFeedUseCase internal constructor(
    private val observeSystemVibeFeed: ObserveSystemVibeFeedUseCase,
) {
    operator fun invoke(limit: Int): Flow<RecommendedFeed> = combine(
        observeSystemVibeFeed(
            vibe = SystemVibe.Recommendations,
            limit = limit,
            excludedBookIds = flowOf(emptySet()),
        ),
        observeSystemVibeFeed(
            vibe = SystemVibe.TopPicks,
            limit = limit,
            excludedBookIds = flowOf(emptySet()),
        ),
    ) { recommendations, topPicks ->
        val recommendationsSettledEmpty = recommendations.books.isEmpty() && recommendations.isLoading.not()

        val shown = if (recommendationsSettledEmpty && topPicks.books.isNotEmpty()) topPicks else recommendations

        val isLoading = shown.books.isEmpty() && (recommendations.isLoading || topPicks.isLoading)

        shown.copy(
            isLoading = isLoading,
            isPreparing = shown.books.isEmpty() &&
                isLoading.not() &&
                (recommendations.isPreparing || topPicks.isPreparing),
        )
    }.distinctUntilChanged()
}
