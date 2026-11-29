package nl.rhaydus.softcover.feature.profile.presentation.screenmodel

import cafe.adriel.voyager.core.model.screenModelScope
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.corpus.domain.usecase.DeleteRecommenderUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommendersUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.UpdateRecommenderUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveRecommenderPageUseCase
import nl.rhaydus.softcover.feature.profile.presentation.action.RecommenderAction
import nl.rhaydus.softcover.feature.profile.presentation.collector.RecommenderCollector
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ToadScreenModel

internal class RecommenderScreenModel(
    recommenderId: Long,
    observeRecommenderPageUseCase: ObserveRecommenderPageUseCase,
    observeRecommendersUseCase: ObserveRecommendersUseCase,
    updateRecommenderUseCase: UpdateRecommenderUseCase,
    deleteRecommenderUseCase: DeleteRecommenderUseCase,
    dispatchers: AppDispatchers,
    initializers: List<RecommenderCollector>,
) : ToadScreenModel<
        RecommenderUiState,
        RecommenderEvent,
        RecommenderDependencies,
        RecommenderCollector,
        RecommenderLocalVariables,
    >(
        initializers = initializers,
        initialState = RecommenderUiState(),
        initialLocalVariables = RecommenderLocalVariables,
    ) {
    override val dependencies: RecommenderDependencies = RecommenderDependencies(
        recommenderId = recommenderId,
        observeRecommenderPageUseCase = observeRecommenderPageUseCase,
        observeRecommendersUseCase = observeRecommendersUseCase,
        updateRecommenderUseCase = updateRecommenderUseCase,
        deleteRecommenderUseCase = deleteRecommenderUseCase,
        mainDispatcher = dispatchers.main,
        coroutineScope = screenModelScope,
    )

    init {
        startInitializers()
    }

    fun runAction(action: RecommenderAction) = dispatch(action)
}
