package nl.rhaydus.softcover.core.book.domain.usecase

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.BookShelf
import nl.rhaydus.softcover.core.domain.model.ShelfBook
import nl.rhaydus.softcover.core.domain.model.ShelfQuery

class ObserveShelfPageUseCase(
    private val booksRepository: BooksRepository,
) {
    operator fun invoke(
        shelf: BookShelf,
        query: ShelfQuery,
    ): Flow<PagingData<ShelfBook>> = booksRepository.observeShelfPage(
        shelf = shelf,
        query = query,
    )
}
