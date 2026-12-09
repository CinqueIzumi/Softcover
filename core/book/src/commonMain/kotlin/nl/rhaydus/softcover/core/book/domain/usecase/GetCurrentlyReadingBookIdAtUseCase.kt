package nl.rhaydus.softcover.core.book.domain.usecase

import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository

class GetCurrentlyReadingBookIdAtUseCase(
    private val booksRepository: BooksRepository,
) {
    suspend operator fun invoke(position: Int): Int? = booksRepository.getCurrentlyReadingBookIdAt(position = position)
}
