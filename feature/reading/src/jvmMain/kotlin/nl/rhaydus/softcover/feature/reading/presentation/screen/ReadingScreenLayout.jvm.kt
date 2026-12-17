package nl.rhaydus.softcover.feature.reading.presentation.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.designsystem.component.DesktopVerticalScrollbar
import nl.rhaydus.designsystem.layout.rememberBottomBarPadding
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.celebration.MarkAsReadBurst
import nl.rhaydus.softcover.core.component.header.MastheadRefreshAction
import nl.rhaydus.softcover.core.component.header.MastheadRefreshEvent
import nl.rhaydus.softcover.core.component.header.PageMasthead
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.presentation.util.TabReselectScrollToTopEffect
import nl.rhaydus.softcover.feature.reading.presentation.action.OnShowStreakSheetClickAction
import nl.rhaydus.softcover.feature.reading.presentation.action.ReadingAction
import nl.rhaydus.softcover.feature.reading.presentation.action.RefreshAction
import nl.rhaydus.softcover.feature.reading.presentation.component.StreakStrip
import nl.rhaydus.softcover.feature.reading.presentation.component.StreakStripEvent
import nl.rhaydus.softcover.feature.reading.presentation.screen.section.EmptyCurrentlyReadingScreen
import nl.rhaydus.softcover.feature.reading.presentation.screen.section.ReadingFeaturedSection
import nl.rhaydus.softcover.feature.reading.presentation.screen.section.ReadingOverlays
import nl.rhaydus.softcover.feature.reading.presentation.screen.section.alsoReadingItems
import nl.rhaydus.softcover.feature.reading.presentation.screen.section.onHoldItems
import nl.rhaydus.softcover.feature.reading.presentation.screen.section.rememberAlsoReadingShelf
import nl.rhaydus.softcover.feature.reading.presentation.screen.section.rememberLoadedCardSet
import nl.rhaydus.softcover.feature.reading.presentation.screen.section.rememberOnHoldCardEventHandler
import nl.rhaydus.softcover.feature.reading.presentation.screen.section.rememberReadingCardEventHandler
import nl.rhaydus.softcover.feature.reading.presentation.screen.section.rememberSessionStarter
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingBookCard
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState

/**
 * Desktop Reading: a static editorial header (greeting, subtitle, streak strip, explicit Refresh
 * control with hover/cursor affordances) above the currently-reading [LazyColumn], which carries a
 * persistent desktop scrollbar. No status-bar insets, no pager, and no pull-to-refresh.
 */
@Composable
internal actual fun ReadingScreenLayout(
    state: ReadingScreenUiState,
    alsoReadingPages: LazyPagingItems<ReadingBookCard>,
    onHoldPages: LazyPagingItems<ReadingBookCard>,
    nightstandBooks: ImmutableList<Book>,
    runAction: (ReadingAction) -> Unit,
    controller: MarkAsReadController,
    onBookClick: (Book) -> Unit,
    onNavigateToSearch: () -> Unit,
) {
    val readingListState = rememberLazyListState()

    TabReselectScrollToTopEffect(
        tab = ReadingTab,
        state = readingListState,
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when {
                    state.featured != null || state.isLoading -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            DesktopReadingHeader(
                                state = state,
                                runAction = runAction,
                                onExpandStreak = { runAction(OnShowStreakSheetClickAction) },
                            )

                            DesktopReadingContent(
                                state = state,
                                alsoReadingPages = alsoReadingPages,
                                onHoldPages = onHoldPages,
                                nightstandBooks = nightstandBooks,
                                runAction = runAction,
                                onBookClick = onBookClick,
                                controller = controller,
                                listState = readingListState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            )
                        }
                    }

                    else -> EmptyCurrentlyReadingScreen(
                        trendingBooks = state.trendingBooks,
                        pickUpNext = state.pickUpNext,
                        onHoldPages = onHoldPages,
                        onHoldCount = state.onHoldCount,
                        onHoldFold = state.onHoldFold,
                        runAction = runAction,
                        trendingTile = state.trendingTile,
                        pickUpNextHeader = state.pickUpNextHeader,
                        trendingHeader = state.trendingHeader,
                        emptyState = state.emptyCurrentlyReading,
                        streakEnabled = state.streakEnabled,
                        streakStrip = state.streakStrip,
                        onExpandStreak = { runAction(OnShowStreakSheetClickAction) },
                        onBookClick = onBookClick,
                        onNavigateToSearch = onNavigateToSearch,
                    )
                }
            }

            ReadingOverlays(
                state = state,
                runAction = runAction,
                controller = controller,
            )
        }

        MarkAsReadBurst(
            model = controller.burst,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun DesktopReadingContent(
    state: ReadingScreenUiState,
    alsoReadingPages: LazyPagingItems<ReadingBookCard>,
    onHoldPages: LazyPagingItems<ReadingBookCard>,
    nightstandBooks: ImmutableList<Book>,
    runAction: (ReadingAction) -> Unit,
    onBookClick: (Book) -> Unit,
    controller: MarkAsReadController,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val alsoReading = rememberAlsoReadingShelf(
        pages = alsoReadingPages,
        isLoading = state.isLoading,
    )

    val onStartSession = rememberSessionStarter(
        books = nightstandBooks,
        runAction = runAction,
    )

    val onAlsoReadingEvent = rememberReadingCardEventHandler(
        alsoReading = alsoReading.cardSet,
        runAction = runAction,
        onBookClick = onBookClick,
        onStartSession = onStartSession,
    )

    val onOnHoldEvent = rememberOnHoldCardEventHandler(
        onHold = rememberLoadedCardSet(pages = onHoldPages),
        runAction = runAction,
        onBookClick = onBookClick,
    )

    Box(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = Spacing.xs,
                bottom = Spacing.xl + rememberBottomBarPadding(),
            ),
        ) {
            item(key = "featured") {
                ReadingFeaturedSection(
                    state = state,
                    runAction = runAction,
                    onBookClick = onBookClick,
                    onStartSession = onStartSession,
                    controller = controller,
                )
            }

            if (state.hasAlsoReading) {
                alsoReadingItems(
                    header = state.visibleAlsoReadingHeader,
                    shelf = alsoReading,
                    controller = controller,
                    onCardEvent = onAlsoReadingEvent,
                )
            }

            if (state.hasOnHold) {
                onHoldItems(
                    fold = state.onHoldFold,
                    pages = onHoldPages,
                    runAction = runAction,
                    onCardEvent = onOnHoldEvent,
                )
            }
        }

        DesktopVerticalScrollbar(
            listState = listState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(vertical = Spacing.xxs),
        )
    }
}

@Composable
private fun DesktopReadingHeader(
    state: ReadingScreenUiState,
    runAction: (ReadingAction) -> Unit,
    onExpandStreak: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = Spacing.gutter,
                end = Spacing.sm,
                top = Spacing.md,
            ),
    ) {
        PageMasthead(model = state.visibleMasthead) {
            MastheadRefreshAction(
                model = state.mastheadRefresh,
                onEvent = {
                    when (it) {
                        MastheadRefreshEvent.Refresh -> runAction(RefreshAction)
                    }
                },
            )
        }

        if (state.streakEnabled && (state.isLoading || state.streakStrip.days.isNotEmpty())) {
            Spacer(modifier = Modifier.height(Spacing.md))

            StreakStrip(
                model = state.streakStrip,
                onEvent = { event ->
                    when (event) {
                        StreakStripEvent.Clicked -> onExpandStreak()
                    }
                },
            )
        }

        Spacer(modifier = Modifier.height(Spacing.xxs))
    }
}
