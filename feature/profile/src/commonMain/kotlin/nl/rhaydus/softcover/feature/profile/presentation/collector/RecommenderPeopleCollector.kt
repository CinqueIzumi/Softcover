package nl.rhaydus.softcover.feature.profile.presentation.collector

import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope

internal class RecommenderPeopleCollector : RecommenderCollector {
    override suspend fun onLaunch(
        scope: ActionScope<RecommenderUiState, RecommenderEvent, RecommenderLocalVariables>,
        dependencies: RecommenderDependencies,
    ) {
        dependencies.observeRecommendersUseCase().collect { people ->
            scope.setState { it.copy(people = people.toImmutableList()) }
        }
    }
}
