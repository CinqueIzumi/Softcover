package nl.rhaydus.softcover.feature.profile.presentation.action

import nl.rhaydus.softcover.feature.profile.presentation.event.PeopleEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.PeopleDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState
import nl.rhaydus.toad.ActionScope

internal class OnPersonTappedAction(
    private val recommenderId: Long,
) : PeopleAction {
    override suspend fun execute(
        dependencies: PeopleDependencies,
        scope: ActionScope<PeopleUiState, PeopleEvent, PeopleLocalVariables>,
    ) {
        val row = scope.currentState.content.rows.firstOrNull { it.key == recommenderId } ?: return

        if (row.isLoading) return

        scope.sendEvent(event = PeopleEvent.OpenRecommender(recommenderId = recommenderId))
    }
}
