package nl.rhaydus.softcover.feature.book_detail.presentation.action

import kotlinx.coroutines.flow.firstOrNull
import nl.rhaydus.common.AppLog
import nl.rhaydus.common.runCatchingCancellable
import nl.rhaydus.designsystem.util.SnackBarManager
import nl.rhaydus.softcover.feature.book_detail.presentation.event.BookDetailEvent
import nl.rhaydus.softcover.feature.book_detail.presentation.mapper.toRecommendDraft
import nl.rhaydus.softcover.feature.book_detail.presentation.screenmodel.BookDetailDependencies
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailLocalVariables
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailUiState
import nl.rhaydus.toad.ActionScope

internal class OnOpenRecommendSheetAction : BookDetailAction {
    override suspend fun execute(
        dependencies: BookDetailDependencies,
        scope: ActionScope<BookDetailUiState, BookDetailEvent, BookDetailLocalVariables>,
    ) {
        if (scope.currentState.book == null) return

        dependencies.launch {
            runCatchingCancellable {
                dependencies.observeBookRecommendationsUseCase(bookId = scope.currentState.bookId).firstOrNull().orEmpty()
            }
                .onSuccess { recommendations ->
                    scope.setState { state ->
                        state.copy(
                            recommendSheet = state.recommendSheet.copy(draft = recommendations.toRecommendDraft().asOpened()),
                        )
                    }
                }
                .onFailure { error ->
                    AppLog.e("Failed to open who recommended it: $error")

                    SnackBarManager.showSnackbar(title = "Couldn't load who recommended it. Try again.")
                }
        }
    }
}
