package nl.rhaydus.softcover.feature.profile.presentation.action

import nl.rhaydus.designsystem.util.SnackBarManager
import nl.rhaydus.softcover.core.component.sheet.requestClose
import nl.rhaydus.softcover.core.domain.model.NewRecommender
import nl.rhaydus.softcover.feature.profile.presentation.event.PeopleEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.clashesWith
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.PeopleDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState
import nl.rhaydus.toad.ActionScope

internal class OnAddPersonSaveClickAction : PeopleAction {
    override suspend fun execute(
        dependencies: PeopleDependencies,
        scope: ActionScope<PeopleUiState, PeopleEvent, PeopleLocalVariables>,
    ) {
        val draft = scope.currentState.addDraft ?: return

        val trimmed = draft.name.trim()

        if (draft.saving || trimmed.isEmpty() || draft.clashesWith(people = scope.currentState.people)) return

        scope.setState { it.copy(addDraft = it.addDraft?.copy(saving = true)) }

        dependencies.createRecommenderUseCase(
            NewRecommender(
                name = trimmed,
                note = draft.relation.trim().ifEmpty { null },
            ),
        )
            .onSuccess {
                scope.setState { state -> state.copy(addSheet = state.addSheet.requestClose()) }
                scope.sendEvent(event = PeopleEvent.PersonAdded())
            }
            .onFailure {
                scope.setState { state -> state.copy(addDraft = state.addDraft?.copy(saving = false)) }
                SnackBarManager.showSnackbar(title = "Couldn't add them. Try again.")
            }
    }
}
