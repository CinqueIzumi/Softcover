package nl.rhaydus.softcover.core.lists.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository

class ObserveListSummariesUseCase(
    private val listsRepository: ListsRepository,
) {
    operator fun invoke(): Flow<List<BookListSummary>> = listsRepository.observeListSummaries()
}
