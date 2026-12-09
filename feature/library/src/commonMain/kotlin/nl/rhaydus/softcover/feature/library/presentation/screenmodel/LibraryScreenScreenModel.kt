package nl.rhaydus.softcover.feature.library.presentation.screenmodel

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarState
import androidx.paging.PagingData
import cafe.adriel.voyager.core.model.screenModelScope
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.common.AppDispatchers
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
import nl.rhaydus.softcover.feature.library.presentation.action.LibraryAction
import nl.rhaydus.softcover.feature.library.presentation.collector.LibraryCollector
import nl.rhaydus.softcover.feature.library.presentation.event.LibraryEvent
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryBookCard
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryEditionCard
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryLocalVariables
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.toad.ToadScreenModel

internal class LibraryScreenScreenModel(
    refreshLibraryUseCase: RefreshLibraryUseCase,
    getLibraryGridLayoutAsFlowUseCase: GetLibraryGridLayoutAsFlowUseCase,
    setLibraryGridLayoutUseCase: SetLibraryGridLayoutUseCase,
    getLibrarySortSettingsAsFlowUseCase: GetLibrarySortSettingsAsFlowUseCase,
    setLibrarySortUseCase: SetLibrarySortUseCase,
    getDateStyleAsFlowUseCase: GetDateStyleAsFlowUseCase,
    getEnabledStatusCodesAsFlowUseCase: GetEnabledStatusCodesAsFlowUseCase,
    getEnabledListIdsAsFlowUseCase: GetEnabledListIdsAsFlowUseCase,
    getLibraryTabOrderAsFlowUseCase: GetLibraryTabOrderAsFlowUseCase,
    observeListSummariesUseCase: ObserveListSummariesUseCase,
    observeListEntriesForBooksUseCase: ObserveListEntriesForBooksUseCase,
    observeShelfStatsUseCase: ObserveShelfStatsUseCase,
    observeShelfFacetsUseCase: ObserveShelfFacetsUseCase,
    observeShelfPageUseCase: ObserveShelfPageUseCase,
    observeBooksByIdsUseCase: ObserveBooksByIdsUseCase,
    observeListStatsUseCase: ObserveListStatsUseCase,
    observeListFacetsUseCase: ObserveListFacetsUseCase,
    observeListPageUseCase: ObserveListPageUseCase,
    getShelfSwipeEnabledAsFlowUseCase: GetShelfSwipeEnabledAsFlowUseCase,
    markBookAsReadUseCase: MarkBookAsReadUseCase,
    markBookAsReadingUseCase: MarkBookAsReadingUseCase,
    markBookAsWantToReadUseCase: MarkBookAsWantToReadUseCase,
    pauseBookUseCase: PauseBookUseCase,
    activeSessionController: ActiveSessionController,
    undoableBookRemover: UndoableBookRemover,
    reorderShelfBooksUseCase: ReorderShelfBooksUseCase,
    addBookToListUseCase: AddBookToListUseCase,
    removeBookFromListUseCase: RemoveBookFromListUseCase,
    reorderListBooksUseCase: ReorderListBooksUseCase,
    setListRankedUseCase: SetListRankedUseCase,
    observeRecommendedFeedUseCase: ObserveRecommendedFeedUseCase,
    refreshRecommendedFeedUseCase: RefreshRecommendedFeedUseCase,
    hideRecommendedBookUseCase: HideRecommendedBookUseCase,
    restoreRecommendedBookUseCase: RestoreRecommendedBookUseCase,
    libraryFilterRequests: LibraryFilterRequests,
    appDispatchers: AppDispatchers,
    flows: List<LibraryCollector>,
) : ToadScreenModel<LibraryUiState, LibraryEvent, LibraryDependencies, LibraryCollector, LibraryLocalVariables>(
        initialState = LibraryUiState(),
        initialLocalVariables = LibraryLocalVariables(),
        initializers = flows,
    ) {
    override val dependencies = LibraryDependencies(
        refreshLibraryUseCase = refreshLibraryUseCase,
        getLibraryGridLayoutAsFlowUseCase = getLibraryGridLayoutAsFlowUseCase,
        setLibraryGridLayoutUseCase = setLibraryGridLayoutUseCase,
        getLibrarySortSettingsAsFlowUseCase = getLibrarySortSettingsAsFlowUseCase,
        setLibrarySortUseCase = setLibrarySortUseCase,
        getDateStyleAsFlowUseCase = getDateStyleAsFlowUseCase,
        getEnabledStatusCodesAsFlowUseCase = getEnabledStatusCodesAsFlowUseCase,
        getEnabledListIdsAsFlowUseCase = getEnabledListIdsAsFlowUseCase,
        getLibraryTabOrderAsFlowUseCase = getLibraryTabOrderAsFlowUseCase,
        observeListSummariesUseCase = observeListSummariesUseCase,
        observeListEntriesForBooksUseCase = observeListEntriesForBooksUseCase,
        observeShelfStatsUseCase = observeShelfStatsUseCase,
        observeShelfFacetsUseCase = observeShelfFacetsUseCase,
        observeShelfPageUseCase = observeShelfPageUseCase,
        observeBooksByIdsUseCase = observeBooksByIdsUseCase,
        observeListStatsUseCase = observeListStatsUseCase,
        observeListFacetsUseCase = observeListFacetsUseCase,
        observeListPageUseCase = observeListPageUseCase,
        getShelfSwipeEnabledAsFlowUseCase = getShelfSwipeEnabledAsFlowUseCase,
        markBookAsReadUseCase = markBookAsReadUseCase,
        markBookAsReadingUseCase = markBookAsReadingUseCase,
        markBookAsWantToReadUseCase = markBookAsWantToReadUseCase,
        pauseBookUseCase = pauseBookUseCase,
        activeSessionController = activeSessionController,
        undoableBookRemover = undoableBookRemover,
        reorderShelfBooksUseCase = reorderShelfBooksUseCase,
        addBookToListUseCase = addBookToListUseCase,
        removeBookFromListUseCase = removeBookFromListUseCase,
        reorderListBooksUseCase = reorderListBooksUseCase,
        setListRankedUseCase = setListRankedUseCase,
        observeRecommendedFeedUseCase = observeRecommendedFeedUseCase,
        refreshRecommendedFeedUseCase = refreshRecommendedFeedUseCase,
        hideRecommendedBookUseCase = hideRecommendedBookUseCase,
        restoreRecommendedBookUseCase = restoreRecommendedBookUseCase,
        libraryFilterRequests = libraryFilterRequests,
        mainDispatcher = appDispatchers.main,
        defaultDispatcher = appDispatchers.default,
        coroutineScope = screenModelScope,
    )

    @OptIn(ExperimentalMaterial3Api::class)
    val headerScrollState: TopAppBarState = TopAppBarState(
        initialHeightOffsetLimit = -Float.MAX_VALUE,
        initialHeightOffset = 0f,
        initialContentOffset = 0f,
    )

    private val bookPagesByTab = mutableMapOf<String, Flow<PagingData<LibraryBookCard>>>()

    private val editionPagesByTab = mutableMapOf<String, Flow<PagingData<LibraryEditionCard>>>()

    init {
        startInitializers()
    }

    fun runAction(action: LibraryAction) = dispatch(action = action)

    fun bookPages(tabId: String): Flow<PagingData<LibraryBookCard>> = bookPagesByTab.getOrPut(tabId) {
        dependencies.bookCardPages(
            tabId = tabId,
            state = state,
        )
    }

    fun editionPages(tabId: String): Flow<PagingData<LibraryEditionCard>> = editionPagesByTab.getOrPut(tabId) {
        dependencies.editionCardPages(
            tabId = tabId,
            state = state,
        )
    }
}
