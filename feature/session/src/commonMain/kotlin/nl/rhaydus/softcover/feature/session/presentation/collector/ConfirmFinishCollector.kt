package nl.rhaydus.softcover.feature.session.presentation.collector

import nl.rhaydus.softcover.feature.session.presentation.event.FocusModeEvent
import nl.rhaydus.softcover.feature.session.presentation.screenmodel.FocusModeDependencies
import nl.rhaydus.softcover.feature.session.presentation.state.FocusModeUiState
import nl.rhaydus.softcover.feature.session.presentation.state.LocalFocusModeVariables
import nl.rhaydus.toad.ActionScope

internal class ConfirmFinishCollector : FocusModeCollector {
    override suspend fun onLaunch(
        scope: ActionScope<FocusModeUiState, FocusModeEvent, LocalFocusModeVariables>,
        dependencies: FocusModeDependencies,
    ) {
        dependencies.getConfirmFinishedBooksAsFlowUseCase().collect { confirm ->
            scope.setState { it.copy(confirmFinish = confirm) }
        }
    }
}
