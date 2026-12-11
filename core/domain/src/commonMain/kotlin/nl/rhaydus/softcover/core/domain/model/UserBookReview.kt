package nl.rhaydus.softcover.core.domain.model

data class UserBookReview(
    val bookId: Int,
    val review: ReviewDocument,
    val reviewedAt: String?,
)
