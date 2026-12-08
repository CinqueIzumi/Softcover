package nl.rhaydus.softcover.feature.profile.presentation.action

import nl.rhaydus.softcover.core.component.person.PersonFormEvent
import nl.rhaydus.softcover.feature.profile.presentation.event.PeopleEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.withFormEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.PeopleDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState
import nl.rhaydus.toad.ActionScope

internal class OnAddPersonFieldChangedAction(private val event: PersonFormEvent) : PeopleAction {
    override suspend fun execute(
        dependencies: PeopleDependencies,
        scope: ActionScope<PeopleUiState, PeopleEvent, PeopleLocalVariables>,
    ) {
        scope.setState { state ->
            state.copy(addDraft = state.addDraft?.withFormEvent(event = event))
        }
    }
}
