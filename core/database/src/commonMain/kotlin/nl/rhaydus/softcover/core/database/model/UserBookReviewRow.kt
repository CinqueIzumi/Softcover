package nl.rhaydus.softcover.core.database.model

data class UserBookReviewRow(
    val bookId: Int,
    val reviewSlateJson: String,
    val reviewedAt: String?,
)
