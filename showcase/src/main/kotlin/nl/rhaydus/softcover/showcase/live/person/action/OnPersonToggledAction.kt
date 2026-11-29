package nl.rhaydus.softcover.showcase.live.person.action

import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.showcase.live.person.event.PersonLiveEvent
import nl.rhaydus.softcover.showcase.live.person.screenmodel.PersonLiveDependencies
import nl.rhaydus.softcover.showcase.live.person.state.PersonLiveLocalVariables
import nl.rhaydus.softcover.showcase.live.person.state.PersonLiveUiState
import nl.rhaydus.toad.ActionScope

internal class OnPersonToggledAction(val key: String) : PersonLiveAction {
    override suspend fun execute(
        dependencies: PersonLiveDependencies,
        scope: ActionScope<PersonLiveUiState, PersonLiveEvent, PersonLiveLocalVariables>,
    ) {
        scope.setState { state ->
            state.copy(
                pick = state.pick
                    .map { if (it.key == key) it.copy(selected = it.selected.not()) else it }
                    .toImmutableList(),
            )
        }
    }
}
