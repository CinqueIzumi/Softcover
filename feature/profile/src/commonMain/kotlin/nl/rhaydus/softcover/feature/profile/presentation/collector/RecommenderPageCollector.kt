package nl.rhaydus.softcover.feature.profile.presentation.collector

import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope

internal class RecommenderPageCollector : RecommenderCollector {
    override suspend fun onLaunch(
        scope: ActionScope<RecommenderUiState, RecommenderEvent, RecommenderLocalVariables>,
        dependencies: RecommenderDependencies,
    ) {
        dependencies.observeRecommenderPageUseCase(dependencies.recommenderId)
            .collect { page -> scope.setState { it.copy(page = page) } }
    }
}
