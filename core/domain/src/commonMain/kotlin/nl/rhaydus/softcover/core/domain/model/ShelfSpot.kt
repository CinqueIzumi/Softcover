package nl.rhaydus.softcover.core.domain.model

data class ShelfSpot(
    val book: Book,
    val position: Int,
    val count: Int,
)
