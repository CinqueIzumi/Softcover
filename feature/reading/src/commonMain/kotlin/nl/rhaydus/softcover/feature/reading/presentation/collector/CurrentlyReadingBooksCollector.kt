package nl.rhaydus.softcover.feature.reading.presentation.collector

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.feature.reading.presentation.event.ReadingScreenEvent
import nl.rhaydus.softcover.feature.reading.presentation.screenmodel.ReadingScreenDependencies
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingLocalVariables
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState
import nl.rhaydus.toad.ActionScope

internal class CurrentlyReadingBooksCollector : ReadingCollector {
    override suspend fun onLaunch(
        scope: ActionScope<ReadingScreenUiState, ReadingScreenEvent, ReadingLocalVariables>,
        dependencies: ReadingScreenDependencies,
    ) {
        combine(
            dependencies.observeInProgressBooksUseCase(
                status = UserBookStatus.CURRENTLY_READING,
                limit = 1,
            ),
            dependencies.observeInProgressSummaryUseCase(status = UserBookStatus.CURRENTLY_READING),
        ) { featured, summary -> featured.firstOrNull() to summary }
            .collectLatest { (featured, summary) ->
                val restCount = (summary.bookCount - 1).coerceAtLeast(0)

                scope.setState {
                    it.copy(
                        featured = featured,
                        readingSummary = summary,
                        hasLoadedBooks = true,
                        alsoReadingHeader = SectionHeaderUiModel.Section(
                            eyebrow = if (restCount == 1) "One more book" else "$restCount more books",
                            headline = "Also on your nightstand",
                        ),
                    )
                }
            }
    }
}
