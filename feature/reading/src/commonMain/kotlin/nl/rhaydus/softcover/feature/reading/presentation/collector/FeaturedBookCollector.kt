package nl.rhaydus.softcover.feature.reading.presentation.collector

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.feature.reading.presentation.event.ReadingScreenEvent
import nl.rhaydus.softcover.feature.reading.presentation.mapper.toDeadlineProgress
import nl.rhaydus.softcover.feature.reading.presentation.mapper.toFeaturedBookUiModel
import nl.rhaydus.softcover.feature.reading.presentation.mapper.toFeaturedProgress
import nl.rhaydus.softcover.feature.reading.presentation.screenmodel.ReadingScreenDependencies
import nl.rhaydus.softcover.feature.reading.presentation.state.FeaturedProgressUiModel
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingLocalVariables
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState
import nl.rhaydus.toad.ActionScope

/**
 * Maps the featured book's display model and progress readout, falling back to the masked stand-in
 * while there is no featured book.
 */
internal class FeaturedBookCollector : ReadingCollector {
    override suspend fun onLaunch(
        scope: ActionScope<ReadingScreenUiState, ReadingScreenEvent, ReadingLocalVariables>,
        dependencies: ReadingScreenDependencies,
    ) {
        scope.state
            .map {
                val featuredBook: Book? = it.books.firstOrNull()

                featuredBook to featuredBook?.let { book -> it.deadlines[book.id] }
            }
            .distinctUntilChanged()
            .collectLatest { (featuredBook, deadline) ->
                val progress = featuredBook
                    ?.toFeaturedProgress(
                        expectedFraction = featuredBook.toDeadlineProgress(deadline)?.expectedFraction,
                    )
                    ?: FeaturedProgressUiModel.Loading

                scope.setState {
                    it.copy(
                        featuredProgress = progress,
                        featuredBookModel = featuredBook?.toFeaturedBookUiModel(),
                    )
                }
            }
    }
}
