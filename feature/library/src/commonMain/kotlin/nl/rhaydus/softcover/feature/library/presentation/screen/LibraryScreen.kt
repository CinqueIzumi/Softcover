package nl.rhaydus.softcover.feature.library.presentation.screen

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.PagingData
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.koinScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.designsystem.haptics.LocalHaptics
import nl.rhaydus.designsystem.util.ObserveAsEvents
import nl.rhaydus.softcover.core.component.haptics.FeedbackEvent
import nl.rhaydus.softcover.core.component.haptics.play
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.presentation.model.BookInitialCover
import nl.rhaydus.softcover.core.presentation.navigation.AppNavigator
import nl.rhaydus.softcover.core.presentation.navigation.LocalBookDetailPresenter
import nl.rhaydus.softcover.core.presentation.navigation.LocalCreateListPresenter
import nl.rhaydus.softcover.core.presentation.navigation.ScreenDestination
import nl.rhaydus.softcover.core.presentation.prefetch.LocalBookDetailPrefetcher
import nl.rhaydus.softcover.core.presentation.prefetch.rememberBookDetailPrefetcher
import nl.rhaydus.softcover.feature.library.presentation.action.LibraryAction
import nl.rhaydus.softcover.feature.library.presentation.action.OnBulkAddToNewListAction
import nl.rhaydus.softcover.feature.library.presentation.event.LibraryEvent
import nl.rhaydus.softcover.feature.library.presentation.mapper.editionTransitionSurface
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.LibraryScreenScreenModel
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryBookCard
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryEditionCard
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import org.koin.compose.koinInject

object LibraryScreen : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow

        val appNavigator = koinInject<AppNavigator>()
        val bookDetailPresenter = LocalBookDetailPresenter.current
        val createListPresenter = LocalCreateListPresenter.current

        val screenModel = koinScreenModel<LibraryScreenScreenModel>()

        val state by screenModel.state.collectAsStateWithLifecycle()
        val localState by screenModel.localState.collectAsStateWithLifecycle()

        val haptics = LocalHaptics.current

        ObserveAsEvents(flow = screenModel.events) { event ->
            if (event is FeedbackEvent) haptics.play(event.feedback)

            when (event) {
                is LibraryEvent.ManageShelvesRequestedEvent -> {
                    navigator.parent?.push(
                        item = appNavigator.screen(ScreenDestination.LibraryVisibilitySettings),
                    )
                }

                is LibraryEvent.CreateListRequestedEvent -> {
                    // Creating a list is a detour out of "put these books on a list", not a new task,
                    // so finishing it returns here: the selection lands on the new list and the chooser
                    // reopens with it ticked. Without this the chooser closes, the list is created
                    // empty, and the reader's original intent is silently dropped.
                    createListPresenter?.open(
                        onListCreated = { listId, listName ->
                            screenModel.runAction(
                                OnBulkAddToNewListAction(
                                    listId = listId,
                                    listName = listName,
                                ),
                            )
                        },
                    )
                }

                is LibraryEvent.BulkMoveAppliedEvent,
                is LibraryEvent.BulkMoveFailedEvent,
                is LibraryEvent.ListMembershipChangedEvent,
                is LibraryEvent.ListMembershipChangeFailedEvent,
                is LibraryEvent.NewListBooksAddFailedEvent,
                is LibraryEvent.ListReorderFailedEvent,
                is LibraryEvent.ListRankedChangeFailedEvent -> Unit
            }
        }

        val prefetcher = rememberBookDetailPrefetcher()

        CompositionLocalProvider(LocalBookDetailPrefetcher provides prefetcher) {
            LibraryScreenLayout(
                state = state,
                runAction = screenModel::runAction,
                gridStateFor = { id -> localState.gridStates[id] ?: LazyGridState() },
                bookPagesFor = screenModel::bookPages,
                editionPagesFor = screenModel::editionPages,
                topAppBarState = screenModel.headerScrollState,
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
                onEditionClick = {
                    val destination = ScreenDestination.BookDetail(
                        id = it.bookId,
                        initialCover = BookInitialCover.fromEdition(edition = it),
                        transitionSurface = editionTransitionSurface(editionId = it.id),
                    )

                    if (bookDetailPresenter != null) {
                        bookDetailPresenter.open(destination)
                    } else {
                        navigator.parent?.push(item = appNavigator.screen(destination))
                    }
                },
                onTabLongPress = {
                    navigator.parent?.push(
                        item = appNavigator.screen(ScreenDestination.LibraryVisibilitySettings),
                    )
                },
            )
        }
    }
}

/**
 * The Library screen body. Desktop (`jvmMain`) and mobile (`mobileMain`) each provide a bespoke
 * `actual`: the shared `ScreenModel` / state / actions wire up identically in [LibraryScreen.Content],
 * and only the rendered layout branches. `expect` cannot carry default argument values, so every
 * parameter is supplied explicitly at the single call site above.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal expect fun LibraryScreenLayout(
    state: LibraryUiState,
    runAction: (LibraryAction) -> Unit,
    onBookClick: (Book) -> Unit,
    onEditionClick: (BookEdition) -> Unit,
    onTabLongPress: () -> Unit,
    gridStateFor: (String) -> LazyGridState,
    bookPagesFor: (String) -> Flow<PagingData<LibraryBookCard>>,
    editionPagesFor: (String) -> Flow<PagingData<LibraryEditionCard>>,
    topAppBarState: TopAppBarState,
)
