package nl.rhaydus.softcover.feature.profile.presentation.action

import nl.rhaydus.softcover.core.component.sheet.open
import nl.rhaydus.softcover.feature.profile.presentation.event.ProfileEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.ProfileDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.LocalProfileVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.ProfileUiState
import nl.rhaydus.softcover.feature.profile.presentation.state.logOutSheet
import nl.rhaydus.toad.ActionScope

internal class OnLogOutSheetOpenAction : ProfileAction {
    override suspend fun execute(
        dependencies: ProfileDependencies,
        scope: ActionScope<ProfileUiState, ProfileEvent, LocalProfileVariables>,
    ) {
        val unsyncedWriteCount: Int? = dependencies.getUnsyncedWriteCountUseCase().getOrNull()

        scope.setState {
            it.copy(logOutSheet = it.logOutSheet.open(model = logOutSheet(unsyncedWriteCount = unsyncedWriteCount)))
        }
    }
}
