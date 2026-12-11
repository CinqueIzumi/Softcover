package nl.rhaydus.softcover.feature.library.presentation.collector

import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.feature.library.presentation.event.LibraryEvent
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.LibraryDependencies
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.observeFacets
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryLocalVariables
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.toad.ActionScope

internal class ShelfFacetsCollector : LibraryCollector {
    override suspend fun onLaunch(
        scope: ActionScope<LibraryUiState, LibraryEvent, LibraryLocalVariables>,
        dependencies: LibraryDependencies,
    ) {
        scope.state
            .map { state ->
                state.visibleTabs.mapNotNull { tab ->
                    state.shelfSourceFor(tabId = tab.id)?.let { source -> tab.id to source }
                }.toMap()
            }
            .distinctUntilChanged()
            .flatMapLatestPerTab { source -> dependencies.observeFacets(source = source) }
            .collectLatest { facets ->
                scope.setState { it.copy(facetsByTab = facets.toImmutableMap()) }
            }
    }
}
