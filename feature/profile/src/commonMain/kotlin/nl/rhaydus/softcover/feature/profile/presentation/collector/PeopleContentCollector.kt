package nl.rhaydus.softcover.feature.profile.presentation.collector

import nl.rhaydus.softcover.feature.profile.presentation.event.PeopleEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.peopleContentUiModel
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.PeopleDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState
import nl.rhaydus.toad.ActionScope

internal class PeopleContentCollector : PeopleCollector {
    override suspend fun onLaunch(
        scope: ActionScope<PeopleUiState, PeopleEvent, PeopleLocalVariables>,
        dependencies: PeopleDependencies,
    ) {
        dependencies.observeRecommenderStandingsUseCase()
            .collect { standings ->
                scope.setState { it.copy(content = peopleContentUiModel(standings = standings)) }
            }
    }
}
