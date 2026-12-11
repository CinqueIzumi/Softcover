package nl.rhaydus.softcover.core.lists.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.domain.model.ListEntry
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository

class ObserveListEntriesForBooksUseCase(
    private val listsRepository: ListsRepository,
) {
    operator fun invoke(bookIds: Set<Int>): Flow<List<ListEntry>> =
        listsRepository.observeListEntriesForBooks(bookIds = bookIds)
}
