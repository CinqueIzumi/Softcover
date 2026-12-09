package nl.rhaydus.softcover.feature.explore.presentation.collector

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import nl.rhaydus.common.AppLog
import nl.rhaydus.softcover.feature.explore.presentation.event.ExploreEvent
import nl.rhaydus.softcover.feature.explore.presentation.screenmodel.ExploreDependencies
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreLocalVariables
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreScreenUiState
import nl.rhaydus.toad.ActionScope

internal class ContinueSeriesBooksCollector : ExploreCollector {
    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun onLaunch(
        scope: ActionScope<ExploreScreenUiState, ExploreEvent, ExploreLocalVariables>,
        dependencies: ExploreDependencies,
    ) {
        val continueSeriesFlow = dependencies.continueSeriesRefreshTrigger
            .flatMapLatest {
                dependencies.getContinueSeriesBooksUseCase()
            }
            .catch { error ->
                AppLog.e(
                    error,
                    "Failed to fetch continue-series books",
                )

                emit(emptyList())
            }

        continueSeriesFlow.flatMapLatest { suggestions ->
            dependencies.observeLibraryCopiesUseCase(books = suggestions.map { it.book })
                .map { books -> suggestions.zip(books) { suggestion, book -> suggestion.copy(book = book) } }
        }.collectLatest { suggestions ->
            scope.setState {
                it.copy(
                    continueSeriesBooks = suggestions.toImmutableList(),
                    loadingContinueSeriesBooks = false,
                )
            }
        }
    }
}
