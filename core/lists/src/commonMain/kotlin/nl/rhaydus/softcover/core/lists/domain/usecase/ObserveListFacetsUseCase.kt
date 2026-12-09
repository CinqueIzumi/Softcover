package nl.rhaydus.softcover.core.lists.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository

class ObserveListFacetsUseCase(
    private val listsRepository: ListsRepository,
) {
    operator fun invoke(listId: Int): Flow<ShelfFacets> = listsRepository.observeListFacets(listId = listId)
}
