package nl.rhaydus.softcover.core.book.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.Book

class GetWantToReadUserBooksUseCase(
    private val booksRepository: BooksRepository,
) {
    operator fun invoke(limit: Int): Flow<List<Book>> = booksRepository.observeNewestWantToReadBooks(limit = limit)
}
