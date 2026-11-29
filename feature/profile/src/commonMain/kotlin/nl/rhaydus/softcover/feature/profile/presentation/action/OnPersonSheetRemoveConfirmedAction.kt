package nl.rhaydus.softcover.feature.profile.presentation.action

import nl.rhaydus.softcover.core.component.sheet.requestClose
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonSheetResult
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope

internal class OnPersonSheetRemoveConfirmedAction : RecommenderAction {
    override suspend fun execute(
        dependencies: RecommenderDependencies,
        scope: ActionScope<RecommenderUiState, RecommenderEvent, RecommenderLocalVariables>,
    ) {
        scope.setState {
            it.copy(personSheet = it.personSheet.requestClose(pending = PersonSheetResult.Remove))
        }
    }
}
