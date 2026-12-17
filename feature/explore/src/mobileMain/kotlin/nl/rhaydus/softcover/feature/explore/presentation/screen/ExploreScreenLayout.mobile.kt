package nl.rhaydus.softcover.feature.explore.presentation.screen

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Scaffold
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.designsystem.layout.rememberBottomBarPadding
import nl.rhaydus.designsystem.theme.StandardPreview
import nl.rhaydus.softcover.core.component.bookcard.BookCardSet
import nl.rhaydus.softcover.core.component.bookcard.toBookCardSet
import nl.rhaydus.softcover.core.component.cover.CoverVariant
import nl.rhaydus.softcover.core.component.state.OfflineEmptyStatePlaceholder
import nl.rhaydus.softcover.core.component.topbar.SearchTopBar
import nl.rhaydus.softcover.core.component.topbar.SearchTopBarEvent
import nl.rhaydus.softcover.core.designsystem.presentation.theme.SoftcoverTheme
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookSeries
import nl.rhaydus.softcover.core.domain.preview.PreviewData
import nl.rhaydus.softcover.core.presentation.util.TabReselectScrollToTopEffect
import nl.rhaydus.softcover.core.presentation.util.scrollToTop
import nl.rhaydus.softcover.core.uibinding.book.toBylineColumnCard
import nl.rhaydus.softcover.core.uibinding.cover.toCoverUiModel
import nl.rhaydus.softcover.feature.explore.data.mock.ExploreMockData
import nl.rhaydus.softcover.feature.explore.domain.model.MoodTag
import nl.rhaydus.softcover.feature.explore.presentation.action.ExploreAction
import nl.rhaydus.softcover.feature.explore.presentation.action.OnClearSearchAction
import nl.rhaydus.softcover.feature.explore.presentation.action.OnQueryChangeAction
import nl.rhaydus.softcover.feature.explore.presentation.action.OnSearchActivatedAction
import nl.rhaydus.softcover.feature.explore.presentation.action.OnSearchDismissedAction
import nl.rhaydus.softcover.feature.explore.presentation.collector.MoodChipsSnapshot
import nl.rhaydus.softcover.feature.explore.presentation.collector.RecentSearchChipsSnapshot
import nl.rhaydus.softcover.feature.explore.presentation.mapper.toRailModel
import nl.rhaydus.softcover.feature.explore.presentation.mapper.toSearchResultCard
import nl.rhaydus.softcover.feature.explore.presentation.mapper.toTrendingCard
import nl.rhaydus.softcover.feature.explore.presentation.screen.section.ActiveSearchContent
import nl.rhaydus.softcover.feature.explore.presentation.screen.section.EditorialContent
import nl.rhaydus.softcover.feature.explore.presentation.screen.section.ExploreOverlays
import nl.rhaydus.softcover.feature.explore.presentation.screen.section.ExploreRail
import nl.rhaydus.softcover.feature.explore.presentation.screen.section.SearchFocusScreen
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreScreenUiState
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreSearchPhase

/**
 * Mobile Explore (explore-3a): a [SearchTopBar] search chrome over one of four bodies,
 * branched on [ExploreScreenUiState.searchPhase] — the editorial feed, the search-focus overlay
 * (recent + "try a mood"), the loading state, or the results list. The cards, the dismiss sheet, the
 * mood grid, and the recent-searches block are the shared shelf pieces; only this
 * Scaffold-and-phase framing is mobile-specific.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal actual fun ExploreScreenLayout(
    state: ExploreScreenUiState,
    runAction: (ExploreAction) -> Unit,
    onBookClick: (Book, String?) -> Unit,
    onScanClick: () -> Unit,
    isOnline: Boolean,
) {
    // Back leaves search before it leaves the screen, one rung per press. With a query or a mood
    // browse on screen the press clears it and hands the feed straight back - OnClearSearchAction
    // drops the chrome's focus along with the results, so there is no third rung to climb - and
    // with only the focus surface open the press closes that. At ExploreSearchPhase.FEED neither
    // handler is enabled, so back belongs to the shell again.
    //
    // Both go through an action rather than touching the field: the search chrome follows state,
    // and clearing platform focus from this side is exactly the desync the component's contract
    // forbids (see `SearchTopBar`).
    //
    // While the keyboard is up the platform eats the first press to put it away, so a focused
    // search costs one press before either handler sees anything. That is the system's back, not
    // the screen's, and is deliberately left alone.
    val clearSearchBackState = rememberNavigationEventState(NavigationEventInfo.None)

    NavigationBackHandler(
        state = clearSearchBackState,
        isBackEnabled = state.hasActiveSearch,
        onBackCancelled = {},
        onBackCompleted = { runAction(OnClearSearchAction) },
    )

    val dismissSearchFocusBackState = rememberNavigationEventState(NavigationEventInfo.None)

    NavigationBackHandler(
        state = dismissSearchFocusBackState,
        isBackEnabled = state.searchPhase == ExploreSearchPhase.FOCUS,
        onBackCancelled = {},
        onBackCompleted = { runAction(OnSearchDismissedAction) },
    )

    val editorialScrollState = rememberScrollState()
    val focusScrollState = rememberScrollState()

    val railListStates = ExploreRail.entries.associateWith { rail ->
        key(rail.staggerKey) { rememberLazyListState() }
    }

    val inResultsPhase = state.searchPhase == ExploreSearchPhase.LOADING ||
        state.searchPhase == ExploreSearchPhase.RESULTS

    val showsResultsList = inResultsPhase &&
        state.searchError == null &&
        state.showsNoSearchResults.not()

    val resultsListState = rememberSaveable(
        showsResultsList,
        saver = LazyListState.Saver,
    ) { LazyListState() }

    val lifted by remember(
        isOnline,
        state.searchPhase,
        showsResultsList,
        editorialScrollState,
        focusScrollState,
        resultsListState,
    ) {
        derivedStateOf {
            when {
                isOnline.not() -> false
                state.searchPhase == ExploreSearchPhase.FEED -> editorialScrollState.canScrollBackward
                state.searchPhase == ExploreSearchPhase.FOCUS -> focusScrollState.canScrollBackward
                showsResultsList -> resultsListState.canScrollBackward
                else -> false
            }
        }
    }

    val pullToRefreshState = rememberPullToRefreshState()

    TabReselectScrollToTopEffect(tab = ExploreTab) { animate ->
        when {
            isOnline.not() -> false
            state.searchPhase == ExploreSearchPhase.FEED -> editorialScrollState.scrollToTop(animate)
            state.searchPhase == ExploreSearchPhase.FOCUS -> focusScrollState.scrollToTop(animate)
            showsResultsList -> resultsListState.scrollToTop(animate)
            else -> false
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            SearchTopBar(
                model = state.searchTopBar,
                lifted = lifted,
                pullToRefreshState = pullToRefreshState,
                onEvent = { event ->
                    when (event) {
                        is SearchTopBarEvent.QueryChanged -> runAction(OnQueryChangeAction(newQuery = event.query))
                        SearchTopBarEvent.SearchActivated -> runAction(OnSearchActivatedAction)
                        SearchTopBarEvent.SearchDismissed -> runAction(OnSearchDismissedAction)
                        SearchTopBarEvent.SearchCleared -> runAction(OnClearSearchAction)
                        SearchTopBarEvent.ScanRequested -> onScanClick()
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets.statusBars,
    ) { padding ->
        if (isOnline.not()) {
            state.offlineEmptyState?.let { offlineEmptyState ->
                OfflineEmptyStatePlaceholder(
                    model = offlineEmptyState,
                    modifier = Modifier
                        .padding(padding)
                        .padding(bottom = rememberBottomBarPadding()),
                )
            }

            return@Scaffold
        }

        when (state.searchPhase) {
            ExploreSearchPhase.FEED -> EditorialContent(
                state = state,
                runAction = runAction,
                onBookClick = onBookClick,
                contentPadding = padding,
                scrollState = editorialScrollState,
                railListState = railListStates::getValue,
                pullToRefreshState = pullToRefreshState,
            )

            ExploreSearchPhase.FOCUS -> SearchFocusScreen(
                state = state,
                runAction = runAction,
                contentPadding = padding,
                scrollState = focusScrollState,
            )

            ExploreSearchPhase.LOADING, ExploreSearchPhase.RESULTS -> ActiveSearchContent(
                state = state,
                runAction = runAction,
                onBookClick = onBookClick,
                contentPadding = padding,
                listState = resultsListState,
            )
        }
    }

    ExploreOverlays(
        state = state,
        runAction = runAction,
    )
}

private fun List<Book>.toPreviewTrendingSet(): BookCardSet<Book> = map { book ->
    book.toTrendingCard(
        cover = book.toCoverUiModel(
            variant = CoverVariant.Raised,
            shareTransition = true,
            transitionSurface = SURFACE_TRENDING,
        ),
        coverBadge = null,
        transitionSurface = SURFACE_TRENDING,
    ) to book
}.toBookCardSet()

private fun List<Book>.toPreviewRecommendedSet(surface: String): BookCardSet<Book> = map { book ->
    book.toBylineColumnCard(
        cover = book.toCoverUiModel(
            variant = CoverVariant.Raised,
            shareTransition = true,
            transitionSurface = surface,
        ),
        coverBadge = null,
        transitionSurface = surface,
    ) to book
}.toBookCardSet()

private val previewSearchFocusMoodTags = listOf(
    MoodTag(
        id = 1,
        label = "Cosy & comforting",
        slug = "cosy",
        bookCount = 820,
    ),
    MoodTag(
        id = 2,
        label = "Dread & unease",
        slug = "dread",
        bookCount = 1540,
    ),
)

private val previewRecentSearchQueries = persistentListOf(
    "Bubblegum",
    "Earthlings",
    "Convenience Store",
    "Babel",
    "Piranesi",
)

private fun previewMockState() = ExploreScreenUiState(
    previousSearchQueries = previewRecentSearchQueries,
    recentSearchChips = RecentSearchChipsSnapshot(previousSearchQueries = previewRecentSearchQueries).compute(),
    trendingBooks = ExploreMockData.trending.toImmutableList(),
    trending = ExploreRail.TRENDING.toRailModel(set = ExploreMockData.trending.toPreviewTrendingSet()),
    loadingTrendingBooks = false,
    topPicksBooks = ExploreMockData.recommended.toImmutableList(),
    topPicks = ExploreRail.TOP_PICKS.toRailModel(
        set = ExploreMockData.recommended.toPreviewRecommendedSet(surface = SURFACE_TOP_PICKS),
    ),
    loadingTopPicksBooks = false,
    recommendedBooks = ExploreMockData.recommended.toImmutableList(),
    recommended = ExploreRail.RECOMMENDED.toRailModel(
        set = ExploreMockData.recommended.toPreviewRecommendedSet(surface = SURFACE_RECOMMENDED),
    ),
    loadingRecommendedBooks = false,
    continueSeriesBooks = ExploreMockData.continueSeries.toImmutableList(),
    loadingContinueSeriesBooks = false,
    loadingFeaturedUpcomingRelease = false,
    loadingBecauseYouReadBooks = false,
    loadingMoodTags = false,
)

@StandardPreview
@Composable
private fun ExploreScreenPreview() {
    SoftcoverTheme {
        ExploreScreenLayout(
            runAction = {},
            onBookClick = { _, _ -> },
            onScanClick = {},
            isOnline = true,
            state = previewMockState(),
        )
    }
}

@StandardPreview
@Composable
private fun EmptyFirstLaunchExploreScreenPreview() {
    SoftcoverTheme {
        ExploreScreenLayout(
            runAction = {},
            onBookClick = { _, _ -> },
            onScanClick = {},
            isOnline = true,
            state = ExploreScreenUiState(
                trendingBooks = ExploreMockData.trending.toImmutableList(),
                trending = ExploreRail.TRENDING.toRailModel(set = ExploreMockData.trending.toPreviewTrendingSet()),
                loadingTrendingBooks = false,
                topPicksBooks = ExploreMockData.recommended.toImmutableList(),
                topPicks = ExploreRail.TOP_PICKS.toRailModel(
                    set = ExploreMockData.recommended.toPreviewRecommendedSet(surface = SURFACE_TOP_PICKS),
                ),
                loadingTopPicksBooks = false,
                recommendedBooks = ExploreMockData.recommended.toImmutableList(),
                recommended = ExploreRail.RECOMMENDED.toRailModel(
                    set = ExploreMockData.recommended.toPreviewRecommendedSet(surface = SURFACE_RECOMMENDED),
                ),
                loadingRecommendedBooks = false,
                continueSeriesBooks = persistentListOf(),
                loadingContinueSeriesBooks = false,
                previousSearchQueries = persistentListOf(),
                loadingFeaturedUpcomingRelease = false,
                loadingBecauseYouReadBooks = false,
                loadingMoodTags = false,
            ),
        )
    }
}

@StandardPreview
@Composable
private fun LoadingTrendingExploreScreenPreview() {
    SoftcoverTheme {
        ExploreScreenLayout(
            runAction = {},
            onBookClick = { _, _ -> },
            onScanClick = {},
            isOnline = true,
            state = ExploreScreenUiState(
                trendingBooks = persistentListOf(),
                loadingTrendingBooks = true,
                topPicksBooks = ExploreMockData.recommended.toImmutableList(),
                topPicks = ExploreRail.TOP_PICKS.toRailModel(
                    set = ExploreMockData.recommended.toPreviewRecommendedSet(surface = SURFACE_TOP_PICKS),
                ),
                loadingTopPicksBooks = false,
                recommendedBooks = ExploreMockData.recommended.toImmutableList(),
                recommended = ExploreRail.RECOMMENDED.toRailModel(
                    set = ExploreMockData.recommended.toPreviewRecommendedSet(surface = SURFACE_RECOMMENDED),
                ),
                loadingRecommendedBooks = false,
                continueSeriesBooks = ExploreMockData.continueSeries.toImmutableList(),
                loadingContinueSeriesBooks = false,
                previousSearchQueries = persistentListOf("Bubblegum", "Earthlings"),
                recentSearchChips = RecentSearchChipsSnapshot(
                    previousSearchQueries = persistentListOf("Bubblegum", "Earthlings"),
                ).compute(),
                loadingFeaturedUpcomingRelease = false,
                loadingBecauseYouReadBooks = false,
                loadingMoodTags = false,
            ),
        )
    }
}

@StandardPreview
@Composable
private fun LoadingContinueSeriesExploreScreenPreview() {
    SoftcoverTheme {
        ExploreScreenLayout(
            runAction = {},
            onBookClick = { _, _ -> },
            onScanClick = {},
            isOnline = true,
            state = ExploreScreenUiState(
                trendingBooks = ExploreMockData.trending.toImmutableList(),
                trending = ExploreRail.TRENDING.toRailModel(set = ExploreMockData.trending.toPreviewTrendingSet()),
                loadingTrendingBooks = false,
                topPicksBooks = ExploreMockData.recommended.toImmutableList(),
                topPicks = ExploreRail.TOP_PICKS.toRailModel(
                    set = ExploreMockData.recommended.toPreviewRecommendedSet(surface = SURFACE_TOP_PICKS),
                ),
                loadingTopPicksBooks = false,
                recommendedBooks = ExploreMockData.recommended.toImmutableList(),
                recommended = ExploreRail.RECOMMENDED.toRailModel(
                    set = ExploreMockData.recommended.toPreviewRecommendedSet(surface = SURFACE_RECOMMENDED),
                ),
                loadingRecommendedBooks = false,
                continueSeriesBooks = persistentListOf(),
                loadingContinueSeriesBooks = true,
                previousSearchQueries = persistentListOf(),
                loadingFeaturedUpcomingRelease = false,
                loadingBecauseYouReadBooks = false,
                loadingMoodTags = false,
            ),
        )
    }
}

@StandardPreview
@Composable
private fun SearchFocusExploreScreenPreview() {
    SoftcoverTheme {
        ExploreScreenLayout(
            runAction = {},
            onBookClick = { _, _ -> },
            onScanClick = {},
            isOnline = true,
            state = previewMockState().copy(
                searchFocused = true,
                moodTags = previewSearchFocusMoodTags.toImmutableList(),
                moodChips = MoodChipsSnapshot(moodTags = previewSearchFocusMoodTags).compute(),
            ),
        )
    }
}

@StandardPreview
@Composable
private fun OfflineExploreScreenPreview() {
    SoftcoverTheme {
        ExploreScreenLayout(
            runAction = {},
            onBookClick = { _, _ -> },
            onScanClick = {},
            isOnline = false,
            state = previewMockState(),
        )
    }
}

@StandardPreview
@Composable
private fun ActiveExploreScreenPreview() {
    val queriedBooks = listOf(
        PreviewData.baseBook.copy(
            bookTitle = "Last to Leave the Room",
            defaultEdition = PreviewData.baseEdition.copy(releaseYear = 2023),
            rating = 3.7,
            bookSeries = BookSeries(
                id = 1,
                name = "Starling",
                amountOfBooks = 20,
            ),
        ),
        PreviewData.baseBook.copy(
            id = 2,
            bookTitle = "The Last to Leave",
            defaultEdition = PreviewData.baseEdition.copy(releaseYear = 2021),
            rating = 4.2,
            userBook = PreviewData.baseBook.userBook,
            bookSeries = BookSeries(
                id = 1,
                name = "Starling",
                amountOfBooks = 20,
            ),
            positionsInSeries = listOf(2.0),
        ),
        PreviewData.baseBook.copy(
            id = 3,
            bookTitle = "Last One to Leave",
            defaultEdition = PreviewData.baseEdition.copy(releaseYear = 2022),
            rating = 4.0,
        ),
        PreviewData.baseBook.copy(
            id = 4,
            bookTitle = "Will the Last Person To Leave the Planet Please Shut Off the Sun",
            defaultEdition = PreviewData.baseEdition.copy(releaseYear = 2021),
            rating = 0.0,
        ),
    )

    val state = ExploreScreenUiState(
        searchText = "Last to leave",
        queriedBooks = queriedBooks.toImmutableList(),
        searchResults = queriedBooks.map { book ->
            book.toSearchResultCard(
                cover = book.toCoverUiModel(
                    variant = CoverVariant.Flat,
                    shareTransition = true,
                ),
            ) to book
        }.toBookCardSet(),
    )

    SoftcoverTheme {
        ExploreScreenLayout(
            runAction = {},
            onBookClick = { _, _ -> },
            onScanClick = {},
            isOnline = true,
            state = state,
        )
    }
}

@StandardPreview
@Composable
private fun LoadingActiveExploreScreenPreview() {
    SoftcoverTheme {
        ExploreScreenLayout(
            runAction = {},
            onBookClick = { _, _ -> },
            onScanClick = {},
            isOnline = true,
            state = ExploreScreenUiState(
                searchText = "Piranesi",
                queriedBooks = persistentListOf(),
                isLoading = true,
            ),
        )
    }
}

@StandardPreview
@Composable
private fun NoResultsActiveExploreScreenPreview() {
    SoftcoverTheme {
        ExploreScreenLayout(
            runAction = {},
            onBookClick = { _, _ -> },
            onScanClick = {},
            isOnline = true,
            state = ExploreScreenUiState(
                searchText = "qwertyuiop",
                queriedBooks = persistentListOf(),
                isLoading = false,
            ),
        )
    }
}
