package nl.rhaydus.softcover.feature.library.presentation.screenmodel

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import nl.rhaydus.softcover.core.book.domain.usecase.MarkBookAsReadUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.MarkBookAsReadingUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.MarkBookAsWantToReadUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveBooksByIdsUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveShelfFacetsUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveShelfPageUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveShelfStatsUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.PauseBookUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ReorderShelfBooksUseCase
import nl.rhaydus.softcover.core.domain.account.RefreshLibraryUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.AddBookToListUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.HideRecommendedBookUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListEntriesForBooksUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListFacetsUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListPageUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListStatsUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListSummariesUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveRecommendedFeedUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.RefreshRecommendedFeedUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.RemoveBookFromListUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ReorderListBooksUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.RestoreRecommendedBookUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.SetListRankedUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetDateStyleAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetEnabledListIdsAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetEnabledStatusCodesAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetLibraryGridLayoutAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetLibrarySortSettingsAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetLibraryTabOrderAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetShelfSwipeEnabledAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetLibraryGridLayoutUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetLibrarySortUseCase
import nl.rhaydus.softcover.core.presentation.navigation.LibraryFilterRequests
import nl.rhaydus.softcover.core.presentation.removal.UndoableBookRemover
import nl.rhaydus.softcover.core.presentation.session.ActiveSessionController
import nl.rhaydus.toad.ActionDependencies

internal class LibraryDependencies(
    val refreshLibraryUseCase: RefreshLibraryUseCase,
    val getLibraryGridLayoutAsFlowUseCase: GetLibraryGridLayoutAsFlowUseCase,
    val setLibraryGridLayoutUseCase: SetLibraryGridLayoutUseCase,
    val getLibrarySortSettingsAsFlowUseCase: GetLibrarySortSettingsAsFlowUseCase,
    val setLibrarySortUseCase: SetLibrarySortUseCase,
    val getDateStyleAsFlowUseCase: GetDateStyleAsFlowUseCase,
    val getEnabledStatusCodesAsFlowUseCase: GetEnabledStatusCodesAsFlowUseCase,
    val getEnabledListIdsAsFlowUseCase: GetEnabledListIdsAsFlowUseCase,
    val getLibraryTabOrderAsFlowUseCase: GetLibraryTabOrderAsFlowUseCase,
    val observeListSummariesUseCase: ObserveListSummariesUseCase,
    val observeListEntriesForBooksUseCase: ObserveListEntriesForBooksUseCase,
    val observeShelfStatsUseCase: ObserveShelfStatsUseCase,
    val observeShelfFacetsUseCase: ObserveShelfFacetsUseCase,
    val observeShelfPageUseCase: ObserveShelfPageUseCase,
    val observeBooksByIdsUseCase: ObserveBooksByIdsUseCase,
    val observeListStatsUseCase: ObserveListStatsUseCase,
    val observeListFacetsUseCase: ObserveListFacetsUseCase,
    val observeListPageUseCase: ObserveListPageUseCase,
    val getShelfSwipeEnabledAsFlowUseCase: GetShelfSwipeEnabledAsFlowUseCase,
    val markBookAsReadUseCase: MarkBookAsReadUseCase,
    val markBookAsReadingUseCase: MarkBookAsReadingUseCase,
    val markBookAsWantToReadUseCase: MarkBookAsWantToReadUseCase,
    val pauseBookUseCase: PauseBookUseCase,
    val activeSessionController: ActiveSessionController,
    val undoableBookRemover: UndoableBookRemover,
    val reorderShelfBooksUseCase: ReorderShelfBooksUseCase,
    val addBookToListUseCase: AddBookToListUseCase,
    val removeBookFromListUseCase: RemoveBookFromListUseCase,
    val reorderListBooksUseCase: ReorderListBooksUseCase,
    val setListRankedUseCase: SetListRankedUseCase,
    val observeRecommendedFeedUseCase: ObserveRecommendedFeedUseCase,
    val refreshRecommendedFeedUseCase: RefreshRecommendedFeedUseCase,
    val hideRecommendedBookUseCase: HideRecommendedBookUseCase,
    val restoreRecommendedBookUseCase: RestoreRecommendedBookUseCase,
    val libraryFilterRequests: LibraryFilterRequests,
    override val coroutineScope: CoroutineScope,
    override val mainDispatcher: CoroutineDispatcher,
    val defaultDispatcher: CoroutineDispatcher,
) : ActionDependencies()
