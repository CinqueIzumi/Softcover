package nl.rhaydus.softcover.feature.profile.presentation.action

import nl.rhaydus.softcover.core.component.person.PersonFormEvent
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.withFormEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope

internal class OnPersonSheetFieldChangedAction(private val event: PersonFormEvent) : RecommenderAction {
    override suspend fun execute(
        dependencies: RecommenderDependencies,
        scope: ActionScope<RecommenderUiState, RecommenderEvent, RecommenderLocalVariables>,
    ) {
        scope.setState { state ->
            state.copy(personDraft = state.personDraft?.withFormEvent(event = event))
        }
    }
}
