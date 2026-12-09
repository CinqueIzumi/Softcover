package nl.rhaydus.softcover.core.lists.domain.usecase

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.domain.model.ListBook
import nl.rhaydus.softcover.core.domain.model.ShelfQuery
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository

class ObserveListPageUseCase(
    private val listsRepository: ListsRepository,
) {
    operator fun invoke(
        listId: Int,
        query: ShelfQuery,
    ): Flow<PagingData<ListBook>> = listsRepository.observeListPage(
        listId = listId,
        query = query,
    )
}
