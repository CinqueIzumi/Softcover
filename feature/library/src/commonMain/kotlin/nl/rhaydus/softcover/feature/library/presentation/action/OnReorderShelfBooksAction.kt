package nl.rhaydus.softcover.feature.library.presentation.action

import nl.rhaydus.common.AppLog
import nl.rhaydus.softcover.core.domain.model.BookShelf
import nl.rhaydus.softcover.feature.library.presentation.event.LibraryEvent
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.LibraryDependencies
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryLocalVariables
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.softcover.feature.library.presentation.state.ShelfSource
import nl.rhaydus.toad.ActionScope

internal class OnReorderShelfBooksAction(
    private val tabId: String,
    private val startPosition: Int,
    private val orderedBookIds: List<Int>,
) : LibraryAction {
    override suspend fun execute(
        dependencies: LibraryDependencies,
        scope: ActionScope<LibraryUiState, LibraryEvent, LibraryLocalVariables>,
    ) {
        val request = scope.currentState.shelfRequestFor(tabId = tabId) ?: return

        val shelf = (request.source as? ShelfSource.Books)?.shelf as? BookShelf.Status ?: return

        dependencies.reorderShelfBooksUseCase(
            shelf = shelf,
            query = request.query,
            startPosition = startPosition,
            orderedBookIds = orderedBookIds,
        ).onFailure {
            AppLog.e("$it")
        }
    }
}
