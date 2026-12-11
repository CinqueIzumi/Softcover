package nl.rhaydus.softcover.feature.explore.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveBooksByIdsUseCase
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveOwnedBookIdsUseCase

class ObserveLibraryCopiesUseCase(
    private val observeOwnedBookIds: ObserveOwnedBookIdsUseCase,
    private val observeBooksByIds: ObserveBooksByIdsUseCase,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(books: List<Book>): Flow<List<Book>> {
        if (books.isEmpty()) return flowOf(emptyList())

        val fetchedIds = books.map { it.id }

        return observeOwnedBookIds(ids = fetchedIds)
            .map { ownedIds -> fetchedIds.filter { it in ownedIds } }
            .distinctUntilChanged()
            .flatMapLatest { libraryIds -> observeBooksByIds(ids = libraryIds) }
            .map { libraryBooks ->
                val libraryBooksById = libraryBooks.associateBy { it.id }

                books.map { book -> libraryBooksById[book.id] ?: book }
            }
    }
}
