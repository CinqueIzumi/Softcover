package nl.rhaydus.softcover.core.lists.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.domain.model.ShelfQuery
import nl.rhaydus.softcover.core.domain.model.ShelfStats
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository

class ObserveListStatsUseCase(
    private val listsRepository: ListsRepository,
) {
    operator fun invoke(
        listId: Int,
        query: ShelfQuery,
    ): Flow<ShelfStats> = listsRepository.observeListStats(
        listId = listId,
        query = query,
    )
}
