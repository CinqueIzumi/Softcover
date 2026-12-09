package nl.rhaydus.softcover.feature.reading.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.koinScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.designsystem.haptics.LocalHaptics
import nl.rhaydus.designsystem.util.ObserveAsEvents
import nl.rhaydus.softcover.core.component.haptics.FeedbackEvent
import nl.rhaydus.softcover.core.component.haptics.play
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.presentation.model.BookInitialCover
import nl.rhaydus.softcover.core.presentation.navigation.AppNavigator
import nl.rhaydus.softcover.core.presentation.navigation.LocalBookDetailPresenter
import nl.rhaydus.softcover.core.presentation.navigation.ScreenDestination
import nl.rhaydus.softcover.core.presentation.navigation.TabDestination
import nl.rhaydus.softcover.core.presentation.prefetch.LocalBookDetailPrefetcher
import nl.rhaydus.softcover.core.presentation.prefetch.rememberBookDetailPrefetcher
import nl.rhaydus.softcover.feature.reading.presentation.action.ReadingAction
import nl.rhaydus.softcover.feature.reading.presentation.event.ReadingScreenEvent
import nl.rhaydus.softcover.feature.reading.presentation.screen.section.rememberNightstandBooks
import nl.rhaydus.softcover.feature.reading.presentation.screenmodel.ReadingScreenScreenModel
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingBookCard
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState
import org.koin.compose.koinInject

object ReadingScreen : Screen {
    @Composable
    override fun Content() {
        val screenModel = koinScreenModel<ReadingScreenScreenModel>()

        val state by screenModel.state.collectAsStateWithLifecycle()

        val navigator = LocalNavigator.currentOrThrow
        val tabNavigator = LocalTabNavigator.current
        val appNavigator = koinInject<AppNavigator>()
        val bookDetailPresenter = LocalBookDetailPresenter.current

        val haptics = LocalHaptics.current

        val alsoReadingPages = screenModel.alsoReadingPages.collectAsLazyPagingItems()
        val onHoldPages = screenModel.onHoldPages.collectAsLazyPagingItems()

        val nightstandBooks = rememberNightstandBooks(
            featured = state.featured,
            alsoReading = alsoReadingPages,
        )

        val controller = rememberMarkAsReadController(
            books = nightstandBooks,
            runAction = screenModel::runAction,
        )

        val currentController by rememberUpdatedState(controller)

        ObserveAsEvents(flow = screenModel.events) { event ->
            if (event is FeedbackEvent) haptics.play(event.feedback)

            if (event is ReadingScreenEvent.MarkAsReadRequestedEvent) {
                currentController.requestMarkAsRead(
                    book = event.book,
                    actionAt = event.actionAt,
                )
            }
        }

        val prefetcher = if (LocalInspectionMode.current) null else rememberBookDetailPrefetcher()

        CompositionLocalProvider(LocalBookDetailPrefetcher provides prefetcher) {
            ReadingScreenLayout(
                state = state,
                alsoReadingPages = alsoReadingPages,
                onHoldPages = onHoldPages,
                nightstandBooks = nightstandBooks,
                runAction = screenModel::runAction,
                controller = controller,
                onBookClick = {
                    val destination = ScreenDestination.BookDetail(
                        id = it.id,
                        initialCover = BookInitialCover.fromBook(book = it),
                    )

                    if (bookDetailPresenter != null) {
                        bookDetailPresenter.open(destination)
                    } else {
                        navigator.parent?.push(item = appNavigator.screen(destination))
                    }
                },
                onNavigateToSearch = {
                    tabNavigator.current = appNavigator.tab(TabDestination.EXPLORE)
                },
            )
        }
    }
}

/**
 * The Reading screen body. Desktop (`jvmMain`) and mobile (`mobileMain`) each provide a bespoke
 * `actual`: the shared `ScreenModel` / state / actions wire up identically in [ReadingScreen.Content],
 * and only the rendered layout branches. `expect` cannot carry default argument values, so every
 * parameter is supplied explicitly at the single call site above.
 */
@Composable
internal expect fun ReadingScreenLayout(
    state: ReadingScreenUiState,
    alsoReadingPages: LazyPagingItems<ReadingBookCard>,
    onHoldPages: LazyPagingItems<ReadingBookCard>,
    nightstandBooks: ImmutableList<Book>,
    runAction: (ReadingAction) -> Unit,
    controller: MarkAsReadController,
    onBookClick: (Book) -> Unit,
    onNavigateToSearch: () -> Unit,
)
