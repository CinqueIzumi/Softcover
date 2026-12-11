package nl.rhaydus.softcover.core.book.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.BookShelf
import nl.rhaydus.softcover.core.domain.model.ShelfFacets

class ObserveShelfFacetsUseCase(
    private val booksRepository: BooksRepository,
) {
    operator fun invoke(shelf: BookShelf): Flow<ShelfFacets> = booksRepository.observeShelfFacets(shelf = shelf)
}
