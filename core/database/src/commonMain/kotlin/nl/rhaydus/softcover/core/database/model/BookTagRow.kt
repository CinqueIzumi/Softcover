package nl.rhaydus.softcover.core.database.model

data class BookTagRow(
    val bookId: Int,
    val tagId: Int,
    val name: String,
    val category: String,
    val count: Int,
)
