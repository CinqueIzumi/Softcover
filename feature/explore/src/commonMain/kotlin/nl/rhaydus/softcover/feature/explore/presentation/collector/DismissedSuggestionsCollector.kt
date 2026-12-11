package nl.rhaydus.softcover.feature.explore.presentation.collector

import kotlinx.coroutines.flow.combine
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.feature.explore.presentation.event.HiddenSuggestionsEvent
import nl.rhaydus.softcover.feature.explore.presentation.model.HiddenGroupHeaderUiModel
import nl.rhaydus.softcover.feature.explore.presentation.screenmodel.HiddenSuggestionsDependencies
import nl.rhaydus.softcover.feature.explore.presentation.state.HiddenSuggestionsLocalVariables
import nl.rhaydus.softcover.feature.explore.presentation.state.HiddenSuggestionsUiState
import nl.rhaydus.toad.ActionScope

/** Writes the three group counts and their headers in one state change, so the surface leaves loading at once. */
internal class DismissedSuggestionsCollector : HiddenSuggestionsCollector {
    override suspend fun onLaunch(
        scope: ActionScope<HiddenSuggestionsUiState, HiddenSuggestionsEvent, HiddenSuggestionsLocalVariables>,
        dependencies: HiddenSuggestionsDependencies,
    ) {
        combine(
            dependencies.getDismissedContinueSeriesBooksCountUseCase(),
            dependencies.getDismissedContinueSeriesCountUseCase(),
            dependencies.observeHiddenRecommendationsCountUseCase(),
        ) { books, series, recommendations ->
            Triple(
                books,
                series,
                recommendations,
            )
        }.collect { (books, series, recommendations) ->
            scope.setState {
                it.copy(
                    hiddenBooksCount = books,
                    hiddenSeriesCount = series,
                    hiddenRecommendationsCount = recommendations,
                    hiddenBooksGroupHeader = it.hiddenBooksGroupHeader.loaded(count = books),
                    hiddenSeriesGroupHeader = it.hiddenSeriesGroupHeader.loaded(count = series),
                    hiddenRecommendationsGroupHeader = it.hiddenRecommendationsGroupHeader.loaded(count = recommendations),
                )
            }
        }
    }
}

private fun HiddenGroupHeaderUiModel.loaded(count: Int): HiddenGroupHeaderUiModel {
    val inline = header as? SectionHeaderUiModel.Inline

    return copy(
        header = inline?.copy(isLoading = false) ?: header,
        count = count.toString(),
    )
}
