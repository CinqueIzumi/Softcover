package nl.rhaydus.softcover.core.book.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.BookStatus

class ObserveLibraryStatusCountsUseCase(
    private val booksRepository: BooksRepository,
) {
    operator fun invoke(): Flow<Map<BookStatus, Int>> = booksRepository.observeLibraryStatusCounts()
}
