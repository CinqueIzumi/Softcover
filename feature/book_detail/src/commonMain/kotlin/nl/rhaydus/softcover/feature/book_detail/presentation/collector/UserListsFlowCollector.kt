package nl.rhaydus.softcover.feature.book_detail.presentation.collector

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.feature.book_detail.presentation.event.BookDetailEvent
import nl.rhaydus.softcover.feature.book_detail.presentation.screenmodel.BookDetailDependencies
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailLocalVariables
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailUiState
import nl.rhaydus.toad.ActionScope

internal class UserListsFlowCollector : BookDetailCollector {
    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun onLaunch(
        scope: ActionScope<BookDetailUiState, BookDetailEvent, BookDetailLocalVariables>,
        dependencies: BookDetailDependencies,
    ) {
        val listEntries = scope.state
            .map { it.book?.id }
            .distinctUntilChanged()
            .flatMapLatest { bookId ->
                if (bookId == null) {
                    flowOf(emptyList())
                } else {
                    dependencies.observeListEntriesForBooksUseCase(bookIds = setOf(bookId))
                }
            }

        combine(
            dependencies.observeListSummariesUseCase(),
            listEntries,
            ::Pair,
        ).collectLatest { (summaries, entries) ->
            scope.setState {
                it.copy(
                    listSummaries = summaries.toImmutableList(),
                    listEntries = entries.toImmutableList(),
                )
            }
        }
    }
}
