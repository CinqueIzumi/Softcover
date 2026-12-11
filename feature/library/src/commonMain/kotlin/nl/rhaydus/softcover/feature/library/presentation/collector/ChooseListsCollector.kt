package nl.rhaydus.softcover.feature.library.presentation.collector

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.component.sheet.SheetHeaderTrailing
import nl.rhaydus.softcover.core.component.sheet.isClosing
import nl.rhaydus.softcover.core.component.sheet.modelOrNull
import nl.rhaydus.softcover.core.component.sheet.openOrUpdate
import nl.rhaydus.softcover.core.component.sheet.requestClose
import nl.rhaydus.softcover.feature.library.presentation.event.LibraryEvent
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.LibraryDependencies
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.observeBooks
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryLocalVariables
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.toad.ActionScope

internal class ChooseListsCollector : LibraryCollector {
    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun onLaunch(
        scope: ActionScope<LibraryUiState, LibraryEvent, LibraryLocalVariables>,
        dependencies: LibraryDependencies,
    ) {
        val listEntries = scope.state
            .map { it.selectedBookIds }
            .distinctUntilChanged()
            .flatMapLatest { bookIds ->
                if (bookIds.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    dependencies.observeListEntriesForBooksUseCase(bookIds = bookIds)
                }
            }

        val jacketBooks = scope.state
            .map { it.selectedBookIds.take(SheetHeaderTrailing.JacketStack.MAX_COVERS) }
            .distinctUntilChanged()
            .flatMapLatest { bookIds -> dependencies.observeBooks(ids = bookIds) }

        combine(
            scope.state,
            dependencies.observeListSummariesUseCase(),
            listEntries,
            jacketBooks,
            dependencies.getLibraryTabOrderAsFlowUseCase(),
        ) { state, summaries, entries, jackets, tabOrder ->
            state.isChooseListsSheetRequested to state.chooseListsSnapshot(
                listSummaries = summaries,
                listEntries = entries,
                jacketBooks = jackets,
                tabOrder = tabOrder,
            )
        }
            .distinctUntilChanged()
            .collectLatest { (_, snapshot) ->
                scope.setState {
                    val sheet = it.chooseListsSheet
                    val model = snapshot.toUiModel(previous = sheet.modelOrNull.takeUnless { sheet.isClosing })

                    when {
                        it.isChooseListsSheetRequested.not() -> it.copy(chooseListsSheet = sheet.requestClose())
                        model == null -> it
                        else -> it.copy(chooseListsSheet = sheet.openOrUpdate(model = model))
                    }
                }
            }
    }
}
