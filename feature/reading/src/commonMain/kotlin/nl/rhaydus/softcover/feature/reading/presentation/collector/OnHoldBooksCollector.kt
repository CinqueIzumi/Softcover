package nl.rhaydus.softcover.feature.reading.presentation.collector

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.feature.reading.presentation.event.ReadingScreenEvent
import nl.rhaydus.softcover.feature.reading.presentation.mapper.FAN_COVER_COUNT
import nl.rhaydus.softcover.feature.reading.presentation.mapper.onHoldFoldFor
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
            dependencies.observeInProgressSummaryUseCase(status = UserBookStatus.PAUSED),
            dependencies.observeInProgressBooksUseCase(
                status = UserBookStatus.PAUSED,
                limit = FAN_COVER_COUNT,
            ),
            dependencies.observeOnHoldFoldedUseCase(),
        ) { summary, fanBooks, folded ->
            summary.bookCount to onHoldFoldFor(
                bookCount = summary.bookCount,
                fanBooks = fanBooks.map { it.book },
                folded = folded,
            )
        }
            .collectLatest { (count, fold) ->
                scope.setState {
                    it.copy(
                        onHoldCount = count,
                        onHoldFold = fold,
                    )
                }
            }
    }
}
