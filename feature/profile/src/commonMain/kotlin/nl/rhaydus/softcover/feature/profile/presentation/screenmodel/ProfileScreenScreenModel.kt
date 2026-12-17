package nl.rhaydus.softcover.feature.profile.presentation.screenmodel

import cafe.adriel.voyager.core.model.screenModelScope
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.usecase.FillUnfetchedUserBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveUnfetchedUserBookCountUseCase
import nl.rhaydus.softcover.core.domain.account.LogOutAndDeleteUseCase
import nl.rhaydus.softcover.core.domain.connectivity.GetUnsyncedWriteCountUseCase
import nl.rhaydus.softcover.core.domain.util.ObserveCurrentDateUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObservePagesReadUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveReadingActivityUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveReadingHistoryUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveReadingStatsUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveUserProfileDataUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.RefreshUserProfileStatsUseCase
import nl.rhaydus.softcover.feature.profile.presentation.action.ProfileAction
import nl.rhaydus.softcover.feature.profile.presentation.collector.ProfileCollector
import nl.rhaydus.softcover.feature.profile.presentation.event.ProfileEvent
import nl.rhaydus.softcover.feature.profile.presentation.state.LocalProfileVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.ProfileUiState
import nl.rhaydus.toad.ToadScreenModel

internal class ProfileScreenScreenModel(
    observeUserProfileDataUseCase: ObserveUserProfileDataUseCase,
    observeReadingStatsUseCase: ObserveReadingStatsUseCase,
    observePagesReadUseCase: ObservePagesReadUseCase,
    observeReadingHistoryUseCase: ObserveReadingHistoryUseCase,
    observeReadingActivityUseCase: ObserveReadingActivityUseCase,
    observeCurrentDateUseCase: ObserveCurrentDateUseCase,
    observeUnfetchedUserBookCountUseCase: ObserveUnfetchedUserBookCountUseCase,
    fillUnfetchedUserBooksUseCase: FillUnfetchedUserBooksUseCase,
    refreshUserProfileStatsUseCase: RefreshUserProfileStatsUseCase,
    logOutAndDeleteUseCase: LogOutAndDeleteUseCase,
    getUnsyncedWriteCountUseCase: GetUnsyncedWriteCountUseCase,
    dispatchers: AppDispatchers,
    initializers: List<ProfileCollector>,
) : ToadScreenModel<ProfileUiState, ProfileEvent, ProfileDependencies, ProfileCollector, LocalProfileVariables>(
        initializers = initializers,
        initialState = ProfileUiState(),
        initialLocalVariables = LocalProfileVariables(),
    ) {
    override val dependencies: ProfileDependencies = ProfileDependencies(
        observeUserProfileDataUseCase = observeUserProfileDataUseCase,
        observeReadingStatsUseCase = observeReadingStatsUseCase,
        observePagesReadUseCase = observePagesReadUseCase,
        observeReadingHistoryUseCase = observeReadingHistoryUseCase,
        observeReadingActivityUseCase = observeReadingActivityUseCase,
        observeCurrentDateUseCase = observeCurrentDateUseCase,
        observeUnfetchedUserBookCountUseCase = observeUnfetchedUserBookCountUseCase,
        fillUnfetchedUserBooksUseCase = fillUnfetchedUserBooksUseCase,
        refreshUserProfileStatsUseCase = refreshUserProfileStatsUseCase,
        logOutAndDeleteUseCase = logOutAndDeleteUseCase,
        getUnsyncedWriteCountUseCase = getUnsyncedWriteCountUseCase,
        mainDispatcher = dispatchers.main,
        coroutineScope = screenModelScope,
    )

    init {
        startInitializers()
    }

    fun runAction(action: ProfileAction) = dispatch(action)
}
