package nl.rhaydus.softcover.feature.settings.presentation.action

import nl.rhaydus.softcover.feature.settings.presentation.event.SettingsScreenEvent
import nl.rhaydus.softcover.feature.settings.presentation.screenmodel.SettingsScreenDependencies
import nl.rhaydus.softcover.feature.settings.presentation.state.SettingsLocalVariables
import nl.rhaydus.softcover.feature.settings.presentation.state.SettingsScreenUiState
import nl.rhaydus.toad.ActionScope

internal class OnShareDiagnosticLogClickAction : SettingsAction {
    override suspend fun execute(
        dependencies: SettingsScreenDependencies,
        scope: ActionScope<SettingsScreenUiState, SettingsScreenEvent, SettingsLocalVariables>,
    ) {
        dependencies.getDiagnosticLogReportUseCase()
            .onSuccess { report ->
                scope.sendEvent(
                    event = SettingsScreenEvent.ShareDiagnosticLog(
                        fileName = "softcover-diagnostic-log.txt",
                        report = report,
                    ),
                )
            }
            .onFailure {
                OnDiagnosticLogShareFailedAction(reason = "$it").execute(
                    dependencies = dependencies,
                    scope = scope,
                )
            }
    }
}
