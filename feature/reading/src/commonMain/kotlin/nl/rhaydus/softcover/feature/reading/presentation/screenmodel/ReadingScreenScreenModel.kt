package nl.rhaydus.softcover.feature.reading.presentation.screenmodel

import androidx.paging.PagingData
import cafe.adriel.voyager.core.model.screenModelScope
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.usecase.GetWantToReadUserBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.MarkBookAsReadUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveInProgressBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveInProgressPageUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveInProgressSummaryUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveTrendingBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.RecordBookProgressUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.RefreshTrendingBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.SaveBookVerdictUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.UpdateBookProgressUseCase
import nl.rhaydus.softcover.core.domain.account.RefreshLibraryUseCase
import nl.rhaydus.softcover.core.domain.util.ObserveCurrentDateUseCase
import nl.rhaydus.softcover.core.personal.domain.usecase.ObserveReadingJournalHistoryUseCase
import nl.rhaydus.softcover.core.personal.domain.usecase.SyncReadingJournalUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.DismissPlanTodayUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetDateStyleAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetReadingStreakEnabledAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.ObserveOnHoldFoldedUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.ObservePlanTodayDismissalsUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetOnHoldFoldedUseCase
import nl.rhaydus.softcover.core.presentation.session.ActiveSessionController
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveReadingActivityUseCase
import nl.rhaydus.softcover.core.progresssheet.presentation.ProgressSheetSlice
import nl.rhaydus.softcover.core.progresssheet.presentation.mood.MoodMomentSheetSlice
import nl.rhaydus.softcover.feature.reading.presentation.action.ReadingAction
import nl.rhaydus.softcover.feature.reading.presentation.collector.ReadingCollector
import nl.rhaydus.softcover.feature.reading.presentation.event.ReadingScreenEvent
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingBookCard
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingLocalVariables
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState
import nl.rhaydus.toad.ToadScreenModel

internal class ReadingScreenScreenModel(
    observeInProgressBooksUseCase: ObserveInProgressBooksUseCase,
    observeInProgressSummaryUseCase: ObserveInProgressSummaryUseCase,
    observeInProgressPageUseCase: ObserveInProgressPageUseCase,
    updateBookProgressUseCase: UpdateBookProgressUseCase,
    markBookAsReadUseCase: MarkBookAsReadUseCase,
    saveBookVerdictUseCase: SaveBookVerdictUseCase,
    refreshLibraryUseCase: RefreshLibraryUseCase,
    recordBookProgressUseCase: RecordBookProgressUseCase,
    observeCurrentDateUseCase: ObserveCurrentDateUseCase,
    getDateStyleAsFlowUseCase: GetDateStyleAsFlowUseCase,
    observePlanTodayDismissalsUseCase: ObservePlanTodayDismissalsUseCase,
    dismissPlanTodayUseCase: DismissPlanTodayUseCase,
    getWantToReadUserBooksUseCase: GetWantToReadUserBooksUseCase,
    observeOnHoldFoldedUseCase: ObserveOnHoldFoldedUseCase,
    setOnHoldFoldedUseCase: SetOnHoldFoldedUseCase,
    observeTrendingBooksUseCase: ObserveTrendingBooksUseCase,
    refreshTrendingBooksUseCase: RefreshTrendingBooksUseCase,
    observeReadingActivityUseCase: ObserveReadingActivityUseCase,
    getReadingStreakEnabledAsFlowUseCase: GetReadingStreakEnabledAsFlowUseCase,
    progressSheetSlice: ProgressSheetSlice,
    moodMomentSheetSlice: MoodMomentSheetSlice,
    observeReadingJournalHistoryUseCase: ObserveReadingJournalHistoryUseCase,
    syncReadingJournalUseCase: SyncReadingJournalUseCase,
    activeSessionController: ActiveSessionController,
    appDispatchers: AppDispatchers,
    flows: List<ReadingCollector>,
) : ToadScreenModel<ReadingScreenUiState, ReadingScreenEvent, ReadingScreenDependencies, ReadingCollector, ReadingLocalVariables>(
        initialState = ReadingScreenUiState(),
        initialLocalVariables = ReadingLocalVariables(),
        initializers = flows,
    ) {
    override val dependencies = ReadingScreenDependencies(
        coroutineScope = screenModelScope,
        mainDispatcher = appDispatchers.main,
        activeSessionController = activeSessionController,
        observeInProgressBooksUseCase = observeInProgressBooksUseCase,
        observeInProgressSummaryUseCase = observeInProgressSummaryUseCase,
        observeInProgressPageUseCase = observeInProgressPageUseCase,
        updateBookProgressUseCase = updateBookProgressUseCase,
        markBookAsReadUseCase = markBookAsReadUseCase,
        saveBookVerdictUseCase = saveBookVerdictUseCase,
        refreshLibraryUseCase = refreshLibraryUseCase,
        recordBookProgressUseCase = recordBookProgressUseCase,
        observeCurrentDateUseCase = observeCurrentDateUseCase,
        getDateStyleAsFlowUseCase = getDateStyleAsFlowUseCase,
        observePlanTodayDismissalsUseCase = observePlanTodayDismissalsUseCase,
        dismissPlanTodayUseCase = dismissPlanTodayUseCase,
        getWantToReadUserBooksUseCase = getWantToReadUserBooksUseCase,
        observeOnHoldFoldedUseCase = observeOnHoldFoldedUseCase,
        setOnHoldFoldedUseCase = setOnHoldFoldedUseCase,
        observeTrendingBooksUseCase = observeTrendingBooksUseCase,
        refreshTrendingBooksUseCase = refreshTrendingBooksUseCase,
        observeReadingActivityUseCase = observeReadingActivityUseCase,
        getReadingStreakEnabledAsFlowUseCase = getReadingStreakEnabledAsFlowUseCase,
        progressSheetSlice = progressSheetSlice,
        moodMomentSheetSlice = moodMomentSheetSlice,
        observeReadingJournalHistoryUseCase = observeReadingJournalHistoryUseCase,
        syncReadingJournalUseCase = syncReadingJournalUseCase,
    )

    val alsoReadingPages: Flow<PagingData<ReadingBookCard>> = dependencies.alsoReadingCardPages(state = state)

    val onHoldPages: Flow<PagingData<ReadingBookCard>> = dependencies.onHoldCardPages()

    init {
        startInitializers()
    }

    fun runAction(action: ReadingAction) = dispatch(action)
}
