package nl.rhaydus.softcover.core.database.model

data class ListEntryRow(
    val listId: Int,
    val bookId: Int,
    val editionId: Int,
    val addedAt: String?,
)
