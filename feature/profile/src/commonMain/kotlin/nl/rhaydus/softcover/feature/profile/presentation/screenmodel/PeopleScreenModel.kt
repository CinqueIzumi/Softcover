package nl.rhaydus.softcover.feature.profile.presentation.screenmodel

import cafe.adriel.voyager.core.model.screenModelScope
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.corpus.domain.usecase.CreateRecommenderUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommendersUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveRecommenderStandingsUseCase
import nl.rhaydus.softcover.feature.profile.presentation.action.PeopleAction
import nl.rhaydus.softcover.feature.profile.presentation.collector.PeopleCollector
import nl.rhaydus.softcover.feature.profile.presentation.event.PeopleEvent
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState
import nl.rhaydus.toad.ToadScreenModel

internal class PeopleScreenModel(
    observeRecommenderStandingsUseCase: ObserveRecommenderStandingsUseCase,
    observeRecommendersUseCase: ObserveRecommendersUseCase,
    createRecommenderUseCase: CreateRecommenderUseCase,
    dispatchers: AppDispatchers,
    initializers: List<PeopleCollector>,
) : ToadScreenModel<
        PeopleUiState,
        PeopleEvent,
        PeopleDependencies,
        PeopleCollector,
        PeopleLocalVariables,
    >(
        initializers = initializers,
        initialState = PeopleUiState(),
        initialLocalVariables = PeopleLocalVariables,
    ) {
    override val dependencies: PeopleDependencies = PeopleDependencies(
        observeRecommenderStandingsUseCase = observeRecommenderStandingsUseCase,
        observeRecommendersUseCase = observeRecommendersUseCase,
        createRecommenderUseCase = createRecommenderUseCase,
        mainDispatcher = dispatchers.main,
        coroutineScope = screenModelScope,
    )

    init {
        startInitializers()
    }

    fun runAction(action: PeopleAction) = dispatch(action)
}
