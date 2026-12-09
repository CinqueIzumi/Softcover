package nl.rhaydus.softcover.feature.reading.presentation.screen.section

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.feature.reading.presentation.action.ReadingAction
import nl.rhaydus.softcover.feature.reading.presentation.screen.MarkAsReadController
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingBookCard
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReadingBooksColumn(
    state: ReadingScreenUiState,
    alsoReadingPages: LazyPagingItems<ReadingBookCard>,
    onHoldPages: LazyPagingItems<ReadingBookCard>,
    nightstandBooks: ImmutableList<Book>,
    runAction: (ReadingAction) -> Unit,
    onBookClick: (Book) -> Unit,
    controller: MarkAsReadController,
    listState: LazyListState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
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

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        item(key = "header") {
            header()
        }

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
}
