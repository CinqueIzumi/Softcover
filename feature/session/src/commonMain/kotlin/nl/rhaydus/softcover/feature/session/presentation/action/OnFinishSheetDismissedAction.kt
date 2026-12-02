package nl.rhaydus.softcover.feature.session.presentation.action

import androidx.compose.ui.text.input.TextFieldValue
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.component.sheet.dismissed
import nl.rhaydus.softcover.feature.session.presentation.event.FocusModeEvent
import nl.rhaydus.softcover.feature.session.presentation.screenmodel.FocusModeDependencies
import nl.rhaydus.softcover.feature.session.presentation.state.FocusModeUiState
import nl.rhaydus.softcover.feature.session.presentation.state.LocalFocusModeVariables
import nl.rhaydus.toad.ActionScope

internal data object OnFinishSheetDismissedAction : FocusModeAction {
    override suspend fun execute(
        dependencies: FocusModeDependencies,
        scope: ActionScope<FocusModeUiState, FocusModeEvent, LocalFocusModeVariables>,
    ) {
        val finishingBookId = scope.currentState.finishSheet.dismissed()

        scope.setState { it.copy(finishSheet = SheetSession.Closed) }

        scope.setLocalVariables { it.copy(finishQuestionBookId = null) }

        if (finishingBookId != null) {
            dependencies.activeSessionController.finishBook(bookId = finishingBookId)

            scope.sendEvent(FocusModeEvent.PageCommittedEvent())
        } else {
            val storedPage = dependencies.activeSessionController.activeSession.value
                ?.book
                ?.currentRead
                ?.currentPage
                ?: 0

            scope.setState { it.copy(pageDraft = TextFieldValue(text = storedPage.toString())) }
        }
    }
}
