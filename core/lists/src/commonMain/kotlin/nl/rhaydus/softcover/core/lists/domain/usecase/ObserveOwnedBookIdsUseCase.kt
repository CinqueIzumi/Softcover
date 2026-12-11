package nl.rhaydus.softcover.core.lists.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository

/**
 * Ids of the books the reader already owns: on a shelf or on any list. Re-emits as either changes, so a
 * rail filtering by it drops a book the moment it is shelved or listed.
 */
class ObserveOwnedBookIdsUseCase internal constructor(
    private val booksRepository: BooksRepository,
) {
    operator fun invoke(ids: Collection<Int>): Flow<Set<Int>> = booksRepository.observeLibraryBookIdsAmong(ids = ids)
}
