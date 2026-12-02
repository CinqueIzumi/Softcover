package nl.rhaydus.softcover.feature.book_detail.presentation.action

import kotlinx.coroutines.flow.firstOrNull
import nl.rhaydus.common.AppLog
import nl.rhaydus.common.runCatchingCancellable
import nl.rhaydus.designsystem.util.SnackBarManager
import nl.rhaydus.softcover.core.component.haptics.Feedback
import nl.rhaydus.softcover.feature.book_detail.presentation.event.BookDetailEvent
import nl.rhaydus.softcover.feature.book_detail.presentation.mapper.orderedByCount
import nl.rhaydus.softcover.feature.book_detail.presentation.mapper.recommendationCounts
import nl.rhaydus.softcover.feature.book_detail.presentation.mapper.toRecommendationsSave
import nl.rhaydus.softcover.feature.book_detail.presentation.screenmodel.BookDetailDependencies
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailLocalVariables
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailUiState
import nl.rhaydus.toad.ActionScope

internal class OnSaveRecommendAction : BookDetailAction {
    override suspend fun execute(
        dependencies: BookDetailDependencies,
        scope: ActionScope<BookDetailUiState, BookDetailEvent, BookDetailLocalVariables>,
    ) {
        val draft = scope.currentState.recommendSheet.draft ?: return

        scope.setState { state -> state.copy(recommendSheet = state.recommendSheet.copy(draft = null)) }

        dependencies.launch {
            runCatchingCancellable {
                val libraryBookIds = dependencies.getAllUserBooksUseCase().firstOrNull().orEmpty().map { it.id }.toSet()

                val counts = recommendationCounts(
                    recommendations = dependencies.observeAllBookRecommendationsUseCase().firstOrNull().orEmpty(),
                    libraryBookIds = libraryBookIds,
                )

                dependencies.observeRecommendersUseCase().firstOrNull().orEmpty().orderedByCount(counts = counts)
            }
                .onFailure {
                    reportFailure(
                        error = it,
                        scope = scope,
                    )
                }
                .onSuccess { ordered ->
                    val save = draft.toRecommendationsSave(orderedRecommenders = ordered)

                    dependencies.saveBookRecommendationsUseCase(
                        bookId = scope.currentState.bookId,
                        picks = save.picks,
                        unpickedPeople = save.unpickedPeople,
                    )
                        .onSuccess {
                            scope.sendEvent(BookDetailEvent.MutationSucceededEvent(feedback = Feedback.Routine))
                        }
                        .onFailure {
                            reportFailure(
                                error = it,
                                scope = scope,
                            )
                        }
                }
        }
    }

    private fun reportFailure(
        error: Throwable,
        scope: ActionScope<BookDetailUiState, BookDetailEvent, BookDetailLocalVariables>,
    ) {
        AppLog.e("Failed to save who recommended it: $error")

        SnackBarManager.showSnackbar(title = "Couldn't save who recommended it. Try again.")

        scope.sendEvent(BookDetailEvent.MutationFailedEvent())
    }
}
