package nl.rhaydus.softcover.core.profile.domain.model

data class RecommenderRecord(
    val recommended: Int,
    val read: Int,
    val averageRating: Double?,
    val stillOnYourList: Int,
)
