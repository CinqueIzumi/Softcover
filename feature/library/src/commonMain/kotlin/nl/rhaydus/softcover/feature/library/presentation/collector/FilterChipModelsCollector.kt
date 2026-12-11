package nl.rhaydus.softcover.feature.library.presentation.collector

import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import nl.rhaydus.softcover.feature.library.presentation.event.LibraryEvent
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.LibraryDependencies
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryLocalVariables
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.toad.ActionScope

/**
 * Precomputes the Filter sheet's chip models for every tab off [LibraryUiState.facetsByTab], so it
 * recomputes only when the *available* facet values change, never on a draft toggle inside the sheet.
 */
internal class FilterChipModelsCollector : LibraryCollector {
    override suspend fun onLaunch(
        scope: ActionScope<LibraryUiState, LibraryEvent, LibraryLocalVariables>,
        dependencies: LibraryDependencies,
    ) {
        scope.state
            .map { state -> FilterChipModelsSnapshot(facetsByTab = state.facetsByTab) }
            .distinctUntilChanged()
            .collectLatest { snapshot ->
                val chipsByTab = withContext(dependencies.defaultDispatcher) { snapshot.compute() }

                scope.setState { it.copy(filterChipsByTab = chipsByTab.toImmutableMap()) }
            }
    }
}
