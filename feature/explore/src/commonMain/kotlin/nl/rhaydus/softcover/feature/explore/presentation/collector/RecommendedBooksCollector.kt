package nl.rhaydus.softcover.feature.explore.presentation.collector

import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.core.domain.model.SystemVibe
import nl.rhaydus.softcover.core.uibinding.vibe.toSectionHeader
import nl.rhaydus.softcover.feature.explore.presentation.event.ExploreEvent
import nl.rhaydus.softcover.feature.explore.presentation.screenmodel.ExploreDependencies
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreLocalVariables
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreScreenUiState
import nl.rhaydus.toad.ActionScope

internal class RecommendedBooksCollector : ExploreCollector {
    override suspend fun onLaunch(
        scope: ActionScope<ExploreScreenUiState, ExploreEvent, ExploreLocalVariables>,
        dependencies: ExploreDependencies,
    ) {
        dependencies.observeRecommendedRailsUseCase(limit = RECOMMENDED_BOOKS_LIMIT)
            .collect { rails ->
                val topPicks = rails.topPicks
                val recommendations = rails.recommendations

                scope.setState {
                    it.copy(
                        topPicksBooks = topPicks.books.toImmutableList(),
                        loadingTopPicksBooks = topPicks.isLoading,
                        preparingTopPicksBooks = topPicks.isPreparing,
                        topPicksHeader = topPicks.details.toSectionHeader(
                            vibe = SystemVibe.TopPicks,
                            isPreparing = topPicks.isPreparing,
                        ),
                        recommendedBooks = recommendations.books.toImmutableList(),
                        loadingRecommendedBooks = recommendations.isLoading,
                        preparingRecommendedBooks = recommendations.isPreparing,
                        recommendedHeader = recommendations.details.toSectionHeader(
                            vibe = SystemVibe.Recommendations,
                            isPreparing = recommendations.isPreparing,
                        ),
                    )
                }
            }
    }

    private companion object {
        const val RECOMMENDED_BOOKS_LIMIT = 25
    }
}
