package nl.rhaydus.softcover.feature.book_detail.presentation.action

import kotlinx.coroutines.flow.firstOrNull
import nl.rhaydus.common.runCatchingCancellable
import nl.rhaydus.softcover.feature.book_detail.presentation.event.BookDetailEvent
import nl.rhaydus.softcover.feature.book_detail.presentation.mapper.withAddPersonConfirmed
import nl.rhaydus.softcover.feature.book_detail.presentation.screenmodel.BookDetailDependencies
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailLocalVariables
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailUiState
import nl.rhaydus.toad.ActionScope

internal class OnRecommendAddPersonConfirmedAction : BookDetailAction {
    override suspend fun execute(
        dependencies: BookDetailDependencies,
        scope: ActionScope<BookDetailUiState, BookDetailEvent, BookDetailLocalVariables>,
    ) {
        val recommenders = runCatchingCancellable { dependencies.observeRecommendersUseCase().firstOrNull() }
            .getOrNull() ?: return

        scope.setState { state ->
            state.copy(
                recommendSheet = state.recommendSheet.withDraft {
                    it.withAddPersonConfirmed(recommenders = recommenders)
                },
            )
        }
    }
}
