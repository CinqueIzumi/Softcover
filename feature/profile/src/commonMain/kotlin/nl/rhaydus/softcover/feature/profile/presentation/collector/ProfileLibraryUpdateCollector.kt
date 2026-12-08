package nl.rhaydus.softcover.feature.profile.presentation.collector

import nl.rhaydus.softcover.feature.profile.presentation.event.ProfileEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.ProfileDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.LocalProfileVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.ProfileUiState
import nl.rhaydus.toad.ActionScope

internal class ProfileLibraryUpdateCollector : ProfileCollector {
    override suspend fun onLaunch(
        scope: ActionScope<ProfileUiState, ProfileEvent, LocalProfileVariables>,
        dependencies: ProfileDependencies,
    ) {
        runLibraryUpdate(
            observeUnfetchedUserBookCountUseCase = dependencies.observeUnfetchedUserBookCountUseCase,
            fillUnfetchedUserBooksUseCase = dependencies.fillUnfetchedUserBooksUseCase,
            onCallout = { callout -> scope.setState { it.copy(libraryUpdate = callout) } },
        )
    }
}
