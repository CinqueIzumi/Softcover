package nl.rhaydus.softcover.feature.reading.presentation.collector

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import nl.rhaydus.softcover.core.component.bookcard.toBookCardSet
import nl.rhaydus.softcover.feature.reading.presentation.event.ReadingScreenEvent
import nl.rhaydus.softcover.feature.reading.presentation.mapper.toOnHoldCard
import nl.rhaydus.softcover.feature.reading.presentation.mapper.toOnHoldFold
import nl.rhaydus.softcover.feature.reading.presentation.screenmodel.ReadingScreenDependencies
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingLocalVariables
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState
import nl.rhaydus.toad.ActionScope

internal class OnHoldBooksCollector : ReadingCollector {
    override suspend fun onLaunch(
        scope: ActionScope<ReadingScreenUiState, ReadingScreenEvent, ReadingLocalVariables>,
        dependencies: ReadingScreenDependencies,
    ) {
        combine(
            dependencies.getPausedUserBooksUseCase(),
            dependencies.observeOnHoldFoldedUseCase(),
        ) { books, folded -> books to folded }
            .collectLatest { (books, folded) ->
                val rows = books.map { book -> book.toOnHoldCard() to book }.toBookCardSet()

                scope.setState {
                    it.copy(
                        onHold = rows,
                        onHoldFold = books.toOnHoldFold(folded = folded),
                    )
                }
            }
    }
}
