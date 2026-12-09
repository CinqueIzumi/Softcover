package nl.rhaydus.softcover.core.database.model

data class ShelfTagCountRow(
    val id: Int,
    val name: String,
    val category: String,
    val count: Int,
)
