package nl.rhaydus.softcover.feature.profile.presentation.action

import nl.rhaydus.designsystem.util.SnackBarManager
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.component.sheet.dismissed
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonSheetResult
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope

internal class OnPersonSheetDismissedAction : RecommenderAction {
    override suspend fun execute(
        dependencies: RecommenderDependencies,
        scope: ActionScope<RecommenderUiState, RecommenderEvent, RecommenderLocalVariables>,
    ) {
        val pending = scope.currentState.personSheet.dismissed()

        scope.setState {
            it.copy(
                personSheet = SheetSession.Closed,
                personDraft = null,
            )
        }

        when (pending) {
            null -> Unit

            PersonSheetResult.Remove -> dependencies.deleteRecommenderUseCase(id = dependencies.recommenderId)
                .onFailure {
                    SnackBarManager.showSnackbar(title = "Couldn't remove them. Try again.")
                }
                .onSuccess { scope.sendEvent(event = RecommenderEvent.NavigateBack()) }
        }
    }
}
