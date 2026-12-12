package nl.rhaydus.softcover.feature.library.presentation.collector

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.component.sheet.openOrUpdate
import nl.rhaydus.softcover.core.component.sheet.requestClose
import nl.rhaydus.softcover.core.uibinding.session.SessionEndingStatus
import nl.rhaydus.softcover.core.uibinding.session.endSessionSheetScaffold
import nl.rhaydus.softcover.feature.library.presentation.event.LibraryEvent
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.LibraryDependencies
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.observeBooks
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryLocalVariables
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.toad.ActionScope

@OptIn(ExperimentalCoroutinesApi::class)
internal class EndSessionPauseSheetCollector : LibraryCollector {
    override suspend fun onLaunch(
        scope: ActionScope<LibraryUiState, LibraryEvent, LibraryLocalVariables>,
        dependencies: LibraryDependencies,
    ) {
        val sessionBookTitle = scope.state
            .map { it.activeSessionBookId }
            .distinctUntilChanged()
            .flatMapLatest { id -> dependencies.observeBooks(ids = listOfNotNull(id)) }
            .map { books -> books.firstOrNull()?.displayTitle }

        combine(
            scope.state.map { it.endSessionPauseBookIds.isNotEmpty() },
            sessionBookTitle,
            ::Pair,
        )
            .distinctUntilChanged()
            .collectLatest { (requested, title) ->
                scope.setState {
                    it.copy(
                        endSessionPauseSheet = if (requested && it.endSessionPauseBookIds.isNotEmpty()) {
                            it.endSessionPauseSheet.openOrUpdate(
                                model = endSessionSheetScaffold(
                                    bookTitle = title,
                                    targetStatus = SessionEndingStatus.Paused,
                                ),
                            )
                        } else {
                            it.endSessionPauseSheet.requestClose()
                        },
                    )
                }
            }
    }
}
