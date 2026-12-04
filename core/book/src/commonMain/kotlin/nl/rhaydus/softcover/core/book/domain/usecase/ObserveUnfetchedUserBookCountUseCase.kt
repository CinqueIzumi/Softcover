package nl.rhaydus.softcover.core.book.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository

class ObserveUnfetchedUserBookCountUseCase(
    private val booksRepository: BooksRepository,
) {
    operator fun invoke(): Flow<Int> = booksRepository.observeUnfetchedUserBookCount()
}
