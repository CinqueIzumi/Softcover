package nl.rhaydus.softcover.core.domain.model

data class ListEntry(
    val listId: Int,
    val bookId: Int,
    val editionId: Int,
    val addedAt: String?,
)
