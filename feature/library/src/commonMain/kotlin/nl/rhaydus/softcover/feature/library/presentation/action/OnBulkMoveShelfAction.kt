package nl.rhaydus.softcover.feature.library.presentation.action

import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableSet
import nl.rhaydus.common.AppLog
import nl.rhaydus.designsystem.util.SnackBarManager
import nl.rhaydus.softcover.core.component.haptics.Feedback
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.feature.library.presentation.event.LibraryEvent
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.LibraryDependencies
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.loadBooks
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryLocalVariables
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.softcover.feature.library.presentation.state.withSelectedBookIds
import nl.rhaydus.toad.ActionScope

internal class OnBulkMoveShelfAction(
    private val status: UserBookStatus,
    private val explicitBookIds: Set<Int>? = null,
    private val sessionPauseConfirmed: Boolean = false,
) : LibraryAction {
    override suspend fun execute(
        dependencies: LibraryDependencies,
        scope: ActionScope<LibraryUiState, LibraryEvent, LibraryLocalVariables>,
    ) {
        val state = scope.currentState
        val books = dependencies.loadBooks(ids = explicitBookIds ?: state.selectedBookIds)

        if (books.isEmpty()) {
            scope.setState { it.copy(isBulkMoveMenuExpanded = false) }

            return
        }

        val sessionBookId = state.activeSessionBookId

        if (status == UserBookStatus.PAUSED && sessionPauseConfirmed.not() && books.any { it.id == sessionBookId }) {
            scope.setState {
                it.copy(
                    isBulkMoveMenuExpanded = false,
                    endSessionPauseBookIds = books.map { book -> book.id }.toImmutableSet(),
                )
            }

            return
        }

        scope.setState {
            it.copy(
                isBulkMoveMenuExpanded = false,
                bulkActionInProgress = true,
            )
        }

        var failureCount = 0

        for (book in books) {
            val result = when (status) {
                UserBookStatus.READ -> dependencies.markBookAsReadUseCase(book = book)
                UserBookStatus.CURRENTLY_READING -> dependencies.markBookAsReadingUseCase(book = book)
                UserBookStatus.WANT_TO_READ -> dependencies.markBookAsWantToReadUseCase(book = book)
                UserBookStatus.PAUSED -> dependencies.pauseBookUseCase(book = book)
                UserBookStatus.DID_NOT_FINISH -> error(
                    "Bulk move-shelf does not support DID_NOT_FINISH",
                )
            }

            result.onFailure { throwable ->
                AppLog.e(
                    throwable,
                    "Bulk move-shelf failed for book ${book.id}",
                )

                failureCount++
            }
        }

        if (failureCount > 0) {
            val noun = if (failureCount == 1) "book" else "books"

            SnackBarManager.showSnackbar(title = "Couldn't move $failureCount $noun. Try again.")

            scope.sendEvent(LibraryEvent.BulkMoveFailedEvent())
        } else {
            val feedback = if (status == UserBookStatus.READ) Feedback.Milestone else Feedback.Routine

            scope.sendEvent(LibraryEvent.BulkMoveAppliedEvent(feedback = feedback))
        }

        scope.setState {
            it.withSelectedBookIds(persistentSetOf()).copy(
                selectionMode = false,
                bulkActionInProgress = false,
                isBulkMoveMenuExpanded = false,
                isBulkRemoveSheetRequested = false,
                isChooseListsSheetRequested = false,
                listsBeingMutated = persistentSetOf(),
            )
        }
    }
}
