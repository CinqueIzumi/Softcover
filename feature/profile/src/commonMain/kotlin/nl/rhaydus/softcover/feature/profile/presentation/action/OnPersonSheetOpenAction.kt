package nl.rhaydus.softcover.feature.profile.presentation.action

import nl.rhaydus.softcover.core.component.sheet.isOpen
import nl.rhaydus.softcover.core.component.sheet.open
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toPersonDraft
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toPersonSheet
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope

internal class OnPersonSheetOpenAction : RecommenderAction {
    override suspend fun execute(
        dependencies: RecommenderDependencies,
        scope: ActionScope<RecommenderUiState, RecommenderEvent, RecommenderLocalVariables>,
    ) {
        if (scope.currentState.personSheet.isOpen) return

        val page = scope.currentState.page ?: return

        val draft = page.recommender.toPersonDraft()

        scope.setState {
            it.copy(
                personDraft = draft,
                personSheet = it.personSheet.open(
                    model = draft.toPersonSheet(
                        recommended = page.record.recommended,
                        people = it.people,
                        recommenderId = dependencies.recommenderId,
                    ),
                ),
            )
        }
    }
}
