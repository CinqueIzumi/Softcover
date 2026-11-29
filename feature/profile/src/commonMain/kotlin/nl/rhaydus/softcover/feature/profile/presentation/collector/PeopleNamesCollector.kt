package nl.rhaydus.softcover.feature.profile.presentation.collector

import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.feature.profile.presentation.event.PeopleEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.PeopleDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState
import nl.rhaydus.toad.ActionScope

internal class PeopleNamesCollector : PeopleCollector {
    override suspend fun onLaunch(
        scope: ActionScope<PeopleUiState, PeopleEvent, PeopleLocalVariables>,
        dependencies: PeopleDependencies,
    ) {
        dependencies.observeRecommendersUseCase().collect { people ->
            scope.setState { it.copy(people = people.toImmutableList()) }
        }
    }
}
