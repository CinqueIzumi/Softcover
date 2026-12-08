package nl.rhaydus.softcover.feature.profile.presentation.action

import nl.rhaydus.designsystem.util.SnackBarManager
import nl.rhaydus.softcover.core.component.sheet.requestClose
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.clashesWith
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope

internal class OnPersonSheetSaveClickAction : RecommenderAction {
    override suspend fun execute(
        dependencies: RecommenderDependencies,
        scope: ActionScope<RecommenderUiState, RecommenderEvent, RecommenderLocalVariables>,
    ) {
        val draft = scope.currentState.personDraft ?: return

        val trimmed = draft.name.trim()

        val nameTaken = draft.clashesWith(
            people = scope.currentState.people,
            exceptId = dependencies.recommenderId,
        )

        if (draft.saving || trimmed.isEmpty() || nameTaken) return

        scope.setState { it.copy(personDraft = it.personDraft?.copy(saving = true)) }

        dependencies.updateRecommenderUseCase(
            Recommender(
                id = dependencies.recommenderId,
                name = trimmed,
                note = draft.relation.trim().ifEmpty { null },
            ),
        )
            .onSuccess { scope.setState { state -> state.copy(personSheet = state.personSheet.requestClose()) } }
            .onFailure {
                scope.setState { state -> state.copy(personDraft = state.personDraft?.copy(saving = false)) }
                SnackBarManager.showSnackbar(title = "Couldn't save the changes. Try again.")
            }
    }
}
