package nl.rhaydus.softcover.core.database.model

data class ShelfSpotRow(
    val bookId: Int,
    val position: Int,
    val total: Int,
)
