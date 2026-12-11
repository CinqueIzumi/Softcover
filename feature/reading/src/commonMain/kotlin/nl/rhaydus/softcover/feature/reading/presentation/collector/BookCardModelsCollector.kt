package nl.rhaydus.softcover.feature.reading.presentation.collector

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.component.bookcard.BookCardSet
import nl.rhaydus.softcover.core.component.bookcard.toBookCardSet
import nl.rhaydus.softcover.feature.reading.presentation.event.ReadingScreenEvent
import nl.rhaydus.softcover.feature.reading.presentation.mapper.PICK_UP_NEXT_STAND_IN_CARDS
import nl.rhaydus.softcover.feature.reading.presentation.mapper.toPickUpNextCard
import nl.rhaydus.softcover.feature.reading.presentation.screenmodel.ReadingScreenDependencies
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingLocalVariables
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState
import nl.rhaydus.toad.ActionScope

/** Maps the empty-state "Pick up next" tiles to book cards. */
internal class BookCardModelsCollector : ReadingCollector {
    override suspend fun onLaunch(
        scope: ActionScope<ReadingScreenUiState, ReadingScreenEvent, ReadingLocalVariables>,
        dependencies: ReadingScreenDependencies,
    ) {
        scope.state
            .map { it.wantToReadBooks }
            .distinctUntilChanged()
            .collectLatest { pickUpNextBooks ->
                scope.setState {
                    it.copy(
                        pickUpNext = pickUpNextBooks
                            ?.map { book -> book.toPickUpNextCard() to book }
                            ?.toBookCardSet()
                            ?: BookCardSet.standIns(PICK_UP_NEXT_STAND_IN_CARDS),
                    )
                }
            }
    }
}
