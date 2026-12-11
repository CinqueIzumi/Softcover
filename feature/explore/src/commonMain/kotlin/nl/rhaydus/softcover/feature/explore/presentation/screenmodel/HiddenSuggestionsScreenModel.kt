package nl.rhaydus.softcover.feature.explore.presentation.screenmodel

import androidx.paging.PagingData
import cafe.adriel.voyager.core.model.screenModelScope
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.lists.domain.usecase.HideRecommendedBookUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveHiddenRecommendationsCountUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveHiddenRecommendationsUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.RestoreRecommendedBookUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.DismissContinueSeriesBookUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.DismissContinueSeriesUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.EnrichDismissedContinueSeriesMetadataUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetDismissedContinueSeriesBooksCountUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetDismissedContinueSeriesBooksUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetDismissedContinueSeriesCountUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetDismissedContinueSeriesUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.UndoContinueSeriesBookDismissalUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.UndoContinueSeriesDismissalUseCase
import nl.rhaydus.softcover.feature.explore.presentation.action.HiddenSuggestionsAction
import nl.rhaydus.softcover.feature.explore.presentation.collector.HiddenSuggestionsCollector
import nl.rhaydus.softcover.feature.explore.presentation.event.HiddenSuggestionsEvent
import nl.rhaydus.softcover.feature.explore.presentation.model.HiddenSuggestionCard
import nl.rhaydus.softcover.feature.explore.presentation.state.HiddenSuggestionsLocalVariables
import nl.rhaydus.softcover.feature.explore.presentation.state.HiddenSuggestionsUiState
import nl.rhaydus.toad.ToadScreenModel

internal class HiddenSuggestionsScreenModel(
    getDismissedContinueSeriesBooksUseCase: GetDismissedContinueSeriesBooksUseCase,
    getDismissedContinueSeriesUseCase: GetDismissedContinueSeriesUseCase,
    undoContinueSeriesBookDismissalUseCase: UndoContinueSeriesBookDismissalUseCase,
    undoContinueSeriesDismissalUseCase: UndoContinueSeriesDismissalUseCase,
    dismissContinueSeriesBookUseCase: DismissContinueSeriesBookUseCase,
    dismissContinueSeriesUseCase: DismissContinueSeriesUseCase,
    observeHiddenRecommendationsUseCase: ObserveHiddenRecommendationsUseCase,
    getDismissedContinueSeriesBooksCountUseCase: GetDismissedContinueSeriesBooksCountUseCase,
    getDismissedContinueSeriesCountUseCase: GetDismissedContinueSeriesCountUseCase,
    observeHiddenRecommendationsCountUseCase: ObserveHiddenRecommendationsCountUseCase,
    hideRecommendedBookUseCase: HideRecommendedBookUseCase,
    restoreRecommendedBookUseCase: RestoreRecommendedBookUseCase,
    enrichDismissedContinueSeriesMetadataUseCase: EnrichDismissedContinueSeriesMetadataUseCase,
    appDispatchers: AppDispatchers,
    flows: List<HiddenSuggestionsCollector>,
) : ToadScreenModel<
        HiddenSuggestionsUiState,
        HiddenSuggestionsEvent,
        HiddenSuggestionsDependencies,
        HiddenSuggestionsCollector,
        HiddenSuggestionsLocalVariables,
    >(
        initialState = HiddenSuggestionsUiState(),
        initialLocalVariables = HiddenSuggestionsLocalVariables(),
        initializers = flows,
    ) {
    override val dependencies = HiddenSuggestionsDependencies(
        getDismissedContinueSeriesBooksUseCase = getDismissedContinueSeriesBooksUseCase,
        getDismissedContinueSeriesUseCase = getDismissedContinueSeriesUseCase,
        undoContinueSeriesBookDismissalUseCase = undoContinueSeriesBookDismissalUseCase,
        undoContinueSeriesDismissalUseCase = undoContinueSeriesDismissalUseCase,
        dismissContinueSeriesBookUseCase = dismissContinueSeriesBookUseCase,
        dismissContinueSeriesUseCase = dismissContinueSeriesUseCase,
        observeHiddenRecommendationsUseCase = observeHiddenRecommendationsUseCase,
        getDismissedContinueSeriesBooksCountUseCase = getDismissedContinueSeriesBooksCountUseCase,
        getDismissedContinueSeriesCountUseCase = getDismissedContinueSeriesCountUseCase,
        observeHiddenRecommendationsCountUseCase = observeHiddenRecommendationsCountUseCase,
        hideRecommendedBookUseCase = hideRecommendedBookUseCase,
        restoreRecommendedBookUseCase = restoreRecommendedBookUseCase,
        enrichDismissedContinueSeriesMetadataUseCase = enrichDismissedContinueSeriesMetadataUseCase,
        mainDispatcher = appDispatchers.main,
        coroutineScope = screenModelScope,
    )

    val hiddenBooks: Flow<PagingData<HiddenSuggestionCard>> = dependencies.hiddenBookPages()

    val hiddenSeries: Flow<PagingData<HiddenSuggestionCard>> = dependencies.hiddenSeriesPages()

    val hiddenRecommendations: Flow<PagingData<HiddenSuggestionCard>> = dependencies.hiddenRecommendationPages()

    init {
        startInitializers()
    }

    fun runAction(action: HiddenSuggestionsAction) = dispatch(action = action)
}
