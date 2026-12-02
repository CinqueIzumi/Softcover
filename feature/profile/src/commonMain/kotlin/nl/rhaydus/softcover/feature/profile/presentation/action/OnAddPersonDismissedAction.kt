package nl.rhaydus.softcover.feature.profile.presentation.action

import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.feature.profile.presentation.event.PeopleEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.PeopleDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState
import nl.rhaydus.toad.ActionScope

internal class OnAddPersonDismissedAction : PeopleAction {
    override suspend fun execute(
        dependencies: PeopleDependencies,
        scope: ActionScope<PeopleUiState, PeopleEvent, PeopleLocalVariables>,
    ) {
        scope.setState {
            it.copy(
                addSheet = SheetSession.Closed,
                addDraft = null,
            )
        }
    }
}
