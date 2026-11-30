package nl.rhaydus.softcover.feature.session.presentation.action

import androidx.compose.ui.text.TextRange
import nl.rhaydus.softcover.core.component.progress.finishQuestionScaffold
import nl.rhaydus.softcover.core.component.sheet.openOrUpdate
import nl.rhaydus.softcover.core.domain.model.progressReachesEnd
import nl.rhaydus.softcover.feature.session.presentation.event.FocusModeEvent
import nl.rhaydus.softcover.feature.session.presentation.screenmodel.FocusModeDependencies
import nl.rhaydus.softcover.feature.session.presentation.state.FocusModeUiState
import nl.rhaydus.softcover.feature.session.presentation.state.LocalFocusModeVariables
import nl.rhaydus.toad.ActionScope

/**
 * Commits the draft to the active session when focus leaves the field, and only if it differs from
 * the stored page.
 */
internal data object OnPageFocusLostAction : FocusModeAction {
    override suspend fun execute(
        dependencies: FocusModeDependencies,
        scope: ActionScope<FocusModeUiState, FocusModeEvent, LocalFocusModeVariables>,
    ) {
        scope.setLocalVariables { it.copy(isFirstFocusEvent = true) }

        scope.setState {
            it.copy(
                pageDraft = it.pageDraft.copy(selection = TextRange.Zero),
                pageDraftRejected = false,
            )
        }

        val book = dependencies.activeSessionController.activeSession.value?.book

        val storedPage = book
            ?.currentRead
            ?.currentPage
            ?: 0

        scope.currentState.pageDraft.text.toIntOrNull()
            ?.takeIf { it != storedPage }
            ?.let { page ->
                val finishingBook = book?.takeIf {
                    scope.currentState.confirmFinish &&
                        it.progressReachesEnd(
                            newPage = page,
                            newSeconds = null,
                        )
                }

                if (finishingBook != null) {
                    scope.setLocalVariables { it.copy(finishQuestionBookId = finishingBook.id) }

                    scope.setState {
                        it.copy(
                            finishSheet = it.finishSheet.openOrUpdate(
                                model = finishQuestionScaffold(
                                    bookTitle = finishingBook.displayTitle,
                                    isTimed = false,
                                ),
                            ),
                        )
                    }

                    return
                }

                dependencies.activeSessionController.updatePage(newPage = page)

                scope.sendEvent(FocusModeEvent.PageCommittedEvent())
            }
    }
}
