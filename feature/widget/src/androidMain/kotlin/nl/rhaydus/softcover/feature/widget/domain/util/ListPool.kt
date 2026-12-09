package nl.rhaydus.softcover.feature.widget.domain.util

import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickPool

internal class ListPool(
    private val listId: Int,
    override val size: Int,
    private val listsRepository: ListsRepository,
) : RandomPickPool {
    override suspend fun contains(bookId: Int): Boolean = listsRepository.isInListPool(
        listId = listId,
        bookId = bookId,
        statuses = UNREAD_STATUSES,
    )

    override suspend fun bookIdAt(
        offset: Int,
        excludedBookId: Int?,
    ): Int? = listsRepository.getListPoolBookIdAt(
        listId = listId,
        statuses = UNREAD_STATUSES,
        offset = offset,
        excludedBookId = excludedBookId,
    )
}
