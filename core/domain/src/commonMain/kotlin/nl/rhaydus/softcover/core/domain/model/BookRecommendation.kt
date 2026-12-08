package nl.rhaydus.softcover.core.domain.model

data class BookRecommendation(
    val bookId: Int,
    val recommenderId: Long,
    val note: String?,
)
