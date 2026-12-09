package nl.rhaydus.softcover.feature.reading.presentation.screenmodel

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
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
import nl.rhaydus.toad.ActionDependencies

internal data class ReadingScreenDependencies(
    val observeInProgressBooksUseCase: ObserveInProgressBooksUseCase,
    val observeInProgressSummaryUseCase: ObserveInProgressSummaryUseCase,
    val observeInProgressPageUseCase: ObserveInProgressPageUseCase,
    val updateBookProgressUseCase: UpdateBookProgressUseCase,
    val markBookAsReadUseCase: MarkBookAsReadUseCase,
    val saveBookVerdictUseCase: SaveBookVerdictUseCase,
    val refreshLibraryUseCase: RefreshLibraryUseCase,
    val recordBookProgressUseCase: RecordBookProgressUseCase,
    val observeCurrentDateUseCase: ObserveCurrentDateUseCase,
    val getDateStyleAsFlowUseCase: GetDateStyleAsFlowUseCase,
    val observePlanTodayDismissalsUseCase: ObservePlanTodayDismissalsUseCase,
    val dismissPlanTodayUseCase: DismissPlanTodayUseCase,
    val getWantToReadUserBooksUseCase: GetWantToReadUserBooksUseCase,
    val observeOnHoldFoldedUseCase: ObserveOnHoldFoldedUseCase,
    val setOnHoldFoldedUseCase: SetOnHoldFoldedUseCase,
    val observeTrendingBooksUseCase: ObserveTrendingBooksUseCase,
    val refreshTrendingBooksUseCase: RefreshTrendingBooksUseCase,
    val observeReadingActivityUseCase: ObserveReadingActivityUseCase,
    val getReadingStreakEnabledAsFlowUseCase: GetReadingStreakEnabledAsFlowUseCase,
    val progressSheetSlice: ProgressSheetSlice,
    val moodMomentSheetSlice: MoodMomentSheetSlice,
    val observeReadingJournalHistoryUseCase: ObserveReadingJournalHistoryUseCase,
    val syncReadingJournalUseCase: SyncReadingJournalUseCase,
    val activeSessionController: ActiveSessionController,
    override val coroutineScope: CoroutineScope,
    override val mainDispatcher: CoroutineDispatcher,
) : ActionDependencies()
