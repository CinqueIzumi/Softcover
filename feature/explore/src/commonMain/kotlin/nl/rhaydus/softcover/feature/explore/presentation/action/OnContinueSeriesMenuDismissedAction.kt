package nl.rhaydus.softcover.feature.explore.presentation.action

import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.component.sheet.dismissed
import nl.rhaydus.softcover.feature.explore.domain.model.DismissedSeriesBook
import nl.rhaydus.softcover.feature.explore.presentation.event.ExploreEvent
import nl.rhaydus.softcover.feature.explore.presentation.model.ContinueSeriesDismissalKind
import nl.rhaydus.softcover.feature.explore.presentation.screenmodel.ExploreDependencies
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreLocalVariables
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreScreenUiState
import nl.rhaydus.toad.ActionScope

internal class OnContinueSeriesMenuDismissedAction : ExploreAction {
    override suspend fun execute(
        dependencies: ExploreDependencies,
        scope: ActionScope<ExploreScreenUiState, ExploreEvent, ExploreLocalVariables>,
    ) {
        val pending = scope.currentState.continueSeriesMenu.dismissed()

        scope.setState {
            it.copy(
                continueSeriesMenu = SheetSession.Closed,
                continueSeriesMenuBookId = null,
            )
        }

        if (pending == null) return

        val suggestion = scope.currentState.continueSeriesBooks.find { it.book.id == pending.bookId } ?: return

        val book = suggestion.book
        val series = suggestion.membership.series

        val authorText = book.authorString.takeIf { it.isNotBlank() }

        val dismissal: ExploreAction = when (pending.kind) {
            ContinueSeriesDismissalKind.THIS_BOOK -> OnDismissContinueSeriesBookAction(
                book = DismissedSeriesBook(
                    bookId = book.id,
                    title = book.bookTitle,
                    coverUrl = book.coverUrl,
                    authorText = authorText,
                    seriesName = series.name,
                    seriesId = series.id,
                    // The series cursor moves past this book's *last* position, so an omnibus
                    // spanning several positions can't re-match on the next fetch.
                    seriesPosition = suggestion.membership.positions.lastOrNull(),
                ),
            )

            ContinueSeriesDismissalKind.WHOLE_SERIES -> OnDismissContinueSeriesAction(
                seriesId = series.id,
                seriesName = series.name,
                coverUrl = book.coverUrl,
                authorText = authorText,
                bookCount = series.amountOfBooks,
            )
        }

        dismissal.execute(
            dependencies = dependencies,
            scope = scope,
        )
    }
}
