package nl.rhaydus.softcover.feature.library.presentation.collector

import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.presentation.model.LibraryTab
import nl.rhaydus.softcover.feature.library.presentation.event.LibraryEvent
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.LibraryDependencies
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.observeStats
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryLocalVariables
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.toad.ActionScope

internal class ShelfStatsCollector : LibraryCollector {
    override suspend fun onLaunch(
        scope: ActionScope<LibraryUiState, LibraryEvent, LibraryLocalVariables>,
        dependencies: LibraryDependencies,
    ) {
        scope.state
            .map { state ->
                state.visibleTabs.mapNotNull { tab ->
                    state.shelfRequestFor(tabId = tab.id)?.let { request -> tab.id to request }
                }.toMap()
            }
            .distinctUntilChanged()
            .flatMapLatestPerTab { request -> dependencies.observeStats(request = request) }
            .collectLatest { statsByTab ->
                scope.setState { state ->
                    state.copy(
                        tabStatsByTab = statsByTab.toImmutableMap(),
                        isLoading = state.isLoading && LibraryTab.All.id !in statsByTab,
                    )
                }
            }
    }
}
