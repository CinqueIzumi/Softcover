package nl.rhaydus.softcover.showcase.live.person.action

import nl.rhaydus.softcover.core.component.person.PersonFormEvent
import nl.rhaydus.softcover.showcase.live.person.event.PersonLiveEvent
import nl.rhaydus.softcover.showcase.live.person.mapper.applying
import nl.rhaydus.softcover.showcase.live.person.screenmodel.PersonLiveDependencies
import nl.rhaydus.softcover.showcase.live.person.state.PersonLiveLocalVariables
import nl.rhaydus.softcover.showcase.live.person.state.PersonLiveUiState
import nl.rhaydus.toad.ActionScope

internal class OnPersonFormEditedAction(val event: PersonFormEvent) : PersonLiveAction {
    override suspend fun execute(
        dependencies: PersonLiveDependencies,
        scope: ActionScope<PersonLiveUiState, PersonLiveEvent, PersonLiveLocalVariables>,
    ) {
        scope.setState { it.copy(form = it.form.applying(event = event)) }
    }
}
