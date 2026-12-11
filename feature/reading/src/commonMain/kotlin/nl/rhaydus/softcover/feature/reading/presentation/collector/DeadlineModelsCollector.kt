package nl.rhaydus.softcover.feature.reading.presentation.collector

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import nl.rhaydus.softcover.core.uibinding.deadline.toCoverOverlayUiModel
import nl.rhaydus.softcover.core.uibinding.deadline.toDeadlineSummaryUiModel
import nl.rhaydus.softcover.feature.reading.presentation.event.ReadingScreenEvent
import nl.rhaydus.softcover.feature.reading.presentation.mapper.planTodayNudgeFor
import nl.rhaydus.softcover.feature.reading.presentation.mapper.toDeadlineProgress
import nl.rhaydus.softcover.feature.reading.presentation.screenmodel.ReadingScreenDependencies
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingLocalVariables
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState
import nl.rhaydus.toad.ActionScope

/**
 * Maps the featured book's deadline surfaces on the Reading screen off the composition: its cover
 * overlay badge, summary line and the plan-today nudge, which is suppressed once
 * [ReadingScreenUiState.dismissedPlanTodayByBook] carries today's date for it.
 */
internal class DeadlineModelsCollector : ReadingCollector {
    override suspend fun onLaunch(
        scope: ActionScope<ReadingScreenUiState, ReadingScreenEvent, ReadingLocalVariables>,
        dependencies: ReadingScreenDependencies,
    ) {
        combine(
            scope.state,
            dependencies.observeCurrentDateUseCase(),
        ) { state, today ->
            DeadlineModelsSnapshot(
                featured = state.featured,
                dateStyle = state.dateStyle,
                dismissedPlanTodayByBook = state.dismissedPlanTodayByBook,
                today = today,
            )
        }
            .distinctUntilChanged()
            .collectLatest { snapshot ->
                val featuredProgress = snapshot.featured?.let { featured ->
                    featured.book.toDeadlineProgress(featured.deadline)
                }

                val isFeaturedPlanTodayDismissed =
                    snapshot.dismissedPlanTodayByBook[snapshot.featured?.book?.id] == snapshot.today.toString()

                scope.setState {
                    it.copy(
                        featuredDeadlineCoverOverlay = featuredProgress?.toCoverOverlayUiModel(),
                        featuredDeadlineSummary = featuredProgress?.toDeadlineSummaryUiModel(
                            dateStyle = snapshot.dateStyle,
                        ),
                        featuredPaceNudge = planTodayNudgeFor(
                            progress = featuredProgress,
                            visible = isFeaturedPlanTodayDismissed.not(),
                        )
                            ?: it.featuredPaceNudge?.copy(visible = false),
                    )
                }
            }
    }
}
