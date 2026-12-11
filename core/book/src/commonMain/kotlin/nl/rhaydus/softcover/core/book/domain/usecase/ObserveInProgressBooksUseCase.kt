package nl.rhaydus.softcover.core.book.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.ShelfBook
import nl.rhaydus.softcover.core.domain.model.UserBookStatus

class ObserveInProgressBooksUseCase(
    private val booksRepository: BooksRepository,
) {
    operator fun invoke(
        status: UserBookStatus,
        limit: Int,
    ): Flow<List<ShelfBook>> = booksRepository.observeInProgressBooks(
        status = status,
        limit = limit,
    )
}
