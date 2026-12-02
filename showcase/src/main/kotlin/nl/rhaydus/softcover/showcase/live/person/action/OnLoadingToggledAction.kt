package nl.rhaydus.softcover.showcase.live.person.action

import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.showcase.live.person.event.PersonLiveEvent
import nl.rhaydus.softcover.showcase.live.person.mapper.personLoadingToggle
import nl.rhaydus.softcover.showcase.live.person.screenmodel.PersonLiveDependencies
import nl.rhaydus.softcover.showcase.live.person.state.PersonLiveLocalVariables
import nl.rhaydus.softcover.showcase.live.person.state.PersonLiveUiState
import nl.rhaydus.toad.ActionScope

internal class OnLoadingToggledAction(val loading: Boolean) : PersonLiveAction {
    override suspend fun execute(
        dependencies: PersonLiveDependencies,
        scope: ActionScope<PersonLiveUiState, PersonLiveEvent, PersonLiveLocalVariables>,
    ) {
        scope.setState { state ->
            state.copy(
                link = state.link.map { it.copy(isLoading = loading) }.toImmutableList(),
                loadingToggle = personLoadingToggle(loading = loading),
            )
        }
    }
}
