package nl.rhaydus.softcover.feature.library.presentation.state

import nl.rhaydus.softcover.core.domain.model.BookShelf

internal sealed interface ShelfSource {
    data class Books(val shelf: BookShelf) : ShelfSource

    data class CustomList(val listId: Int) : ShelfSource
}
