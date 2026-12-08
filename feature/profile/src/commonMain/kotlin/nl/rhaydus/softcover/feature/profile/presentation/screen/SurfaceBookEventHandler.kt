package nl.rhaydus.softcover.feature.profile.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import cafe.adriel.voyager.navigator.Navigator
import nl.rhaydus.softcover.core.component.bookcard.BookCardEvent
import nl.rhaydus.softcover.core.component.bookcard.BookCardSet
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.presentation.model.BookInitialCover
import nl.rhaydus.softcover.core.presentation.navigation.AppNavigator
import nl.rhaydus.softcover.core.presentation.navigation.ScreenDestination
import nl.rhaydus.softcover.core.presentation.prefetch.rememberPrefetchingBookCardEventHandler
import org.koin.compose.koinInject

/**
 * A book-card handler that opens book detail with the cover's shared-element transition.
 *
 * @param surfaceOf An entry's book and the surface its transition keys are scoped by.
 */
@Composable
internal fun <E : Any> rememberSurfaceBookEventHandler(
    set: BookCardSet<E>,
    navigator: Navigator,
    surfaceOf: (E) -> Pair<Book, String>,
): (BookCardEvent) -> Unit {
    val appNavigator = koinInject<AppNavigator>()
    val currentNavigator by rememberUpdatedState(navigator)
    val currentSurfaceOf by rememberUpdatedState(surfaceOf)

    return rememberPrefetchingBookCardEventHandler(set = set) { event, entry ->
        if (event is BookCardEvent.Clicked) {
            val (book, surface) = currentSurfaceOf(entry)

            val destination = ScreenDestination.BookDetail(
                id = book.id,
                initialCover = BookInitialCover.fromBook(book),
                transitionSurface = surface,
            )

            currentNavigator.push(item = appNavigator.screen(destination))
        }
    }
}
