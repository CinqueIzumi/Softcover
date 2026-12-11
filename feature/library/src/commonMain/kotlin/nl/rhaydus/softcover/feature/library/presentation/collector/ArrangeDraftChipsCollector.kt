package nl.rhaydus.softcover.feature.library.presentation.collector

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
 * Derives the Arrange sheet's layout chips, sort chips and sort-row header off
 * [LibraryUiState.arrangeDraft]; the rows are empty while the sheet is closed (`draft == null`).
 */
internal class ArrangeDraftChipsCollector : LibraryCollector {
    override suspend fun onLaunch(
        scope: ActionScope<LibraryUiState, LibraryEvent, LibraryLocalVariables>,
        dependencies: LibraryDependencies,
    ) {
        scope.state
            .map { state ->
                ArrangeDraftChipsSnapshot(
                    draft = state.arrangeDraft,
                    visibleTabs = state.visibleTabs,
                    listSummaries = state.listSummaries,
                    facets = state.arrangeDraft?.let { draft -> state.facetsByTab[draft.tabId] },
                )
            }
            .distinctUntilChanged()
            .collectLatest { snapshot ->
                val chips = withContext(dependencies.defaultDispatcher) {
                    snapshot.compute()
                }

                scope.setState {
                    it.copy(
                        arrangeLayoutChips = chips.layoutChips,
                        arrangeSortChips = chips.sortChips,
                        arrangeSortHeader = chips.sortHeader,
                    )
                }
            }
    }
}
