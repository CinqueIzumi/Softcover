package nl.rhaydus.softcover.feature.explore.presentation.collector

import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.feature.explore.presentation.event.ExploreEvent
import nl.rhaydus.softcover.feature.explore.presentation.screenmodel.ExploreDependencies
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreLocalVariables
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreScreenUiState
import nl.rhaydus.softcover.feature.explore.presentation.state.toRecommendedHeader
import nl.rhaydus.toad.ActionScope

internal class RecommendedBooksCollector : ExploreCollector {
    override suspend fun onLaunch(
        scope: ActionScope<ExploreScreenUiState, ExploreEvent, ExploreLocalVariables>,
        dependencies: ExploreDependencies,
    ) {
        dependencies.observeRecommendedFeedUseCase(limit = RECOMMENDED_BOOKS_LIMIT)
            .collect { feed ->
                scope.setState {
                    it.copy(
                        recommendedBooks = feed.books.toImmutableList(),
                        loadingRecommendedBooks = feed.isLoading,
                        preparingRecommendedBooks = feed.isPreparing,
                        recommendedHeader = feed.source.toRecommendedHeader(
                            isLoading = feed.isLoading,
                            isPreparing = feed.isPreparing,
                        ),
                    )
                }
            }
    }

    private companion object {
        const val RECOMMENDED_BOOKS_LIMIT = 25
    }
}
