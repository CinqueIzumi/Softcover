package nl.rhaydus.softcover.feature.profile.presentation.screenmodel

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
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
import nl.rhaydus.toad.ActionDependencies

internal data class ProfileDependencies(
    val observeUserProfileDataUseCase: ObserveUserProfileDataUseCase,
    val observeReadingStatsUseCase: ObserveReadingStatsUseCase,
    val observePagesReadUseCase: ObservePagesReadUseCase,
    val observeReadingHistoryUseCase: ObserveReadingHistoryUseCase,
    val observeReadingActivityUseCase: ObserveReadingActivityUseCase,
    val observeCurrentDateUseCase: ObserveCurrentDateUseCase,
    val observeUnfetchedUserBookCountUseCase: ObserveUnfetchedUserBookCountUseCase,
    val fillUnfetchedUserBooksUseCase: FillUnfetchedUserBooksUseCase,
    val refreshUserProfileStatsUseCase: RefreshUserProfileStatsUseCase,
    val logOutAndDeleteUseCase: LogOutAndDeleteUseCase,
    val getUnsyncedWriteCountUseCase: GetUnsyncedWriteCountUseCase,
    override val coroutineScope: CoroutineScope,
    override val mainDispatcher: CoroutineDispatcher,
) : ActionDependencies()
