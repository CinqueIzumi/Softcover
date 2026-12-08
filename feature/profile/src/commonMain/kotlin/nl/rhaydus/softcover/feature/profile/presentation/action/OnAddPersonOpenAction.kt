package nl.rhaydus.softcover.feature.profile.presentation.action

import nl.rhaydus.softcover.core.component.sheet.isOpen
import nl.rhaydus.softcover.core.component.sheet.open
import nl.rhaydus.softcover.feature.profile.presentation.event.PeopleEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toAddPersonSheet
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.PeopleDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonDraft
import nl.rhaydus.toad.ActionScope

internal class OnAddPersonOpenAction : PeopleAction {
    override suspend fun execute(
        dependencies: PeopleDependencies,
        scope: ActionScope<PeopleUiState, PeopleEvent, PeopleLocalVariables>,
    ) {
        if (scope.currentState.addSheet.isOpen) return

        val draft = PersonDraft(
            savedName = "",
            name = "",
            relation = "",
        ).asOpened()

        scope.setState {
            it.copy(
                addDraft = draft,
                addSheet = it.addSheet.open(model = draft.toAddPersonSheet(people = it.people)),
            )
        }
    }
}
