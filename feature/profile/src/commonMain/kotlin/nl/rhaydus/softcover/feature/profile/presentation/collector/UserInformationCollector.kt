package nl.rhaydus.softcover.feature.profile.presentation.collector

import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import nl.rhaydus.softcover.core.presentation.error.onApiFailure
import nl.rhaydus.softcover.feature.profile.presentation.event.ProfileEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.ProfileDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.LocalProfileVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.ProfileUiState
import nl.rhaydus.toad.ActionScope

internal class UserInformationCollector : ProfileCollector {
    override suspend fun onLaunch(
        scope: ActionScope<ProfileUiState, ProfileEvent, LocalProfileVariables>,
        dependencies: ProfileDependencies,
    ) {
        dependencies.launch {
            dependencies.refreshUserProfileStatsUseCase()
                .onApiFailure()
        }

        // The page keeps loading until the library is fetched, so an unfilled library never reads as
        // an empty one.
        combine(
            dependencies.observeUserProfileDataUseCase().filterNotNull(),
            dependencies.observeUnfetchedUserBookCountUseCase.isLibraryFetched(),
        ) { profileData, isLibraryFetched ->
            profileData to isLibraryFetched
        }.collect { (profileData, isLibraryFetched) ->
            scope.setState {
                it.copy(
                    userProfileData = profileData,
                    isLoading = isLibraryFetched.not(),
                )
            }
        }
    }
}
