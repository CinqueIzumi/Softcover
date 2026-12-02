package nl.rhaydus.softcover.core.profile.domain.model

data class TraitRatings<T>(
    val groups: List<TraitRating<T>>,
    val leftOut: List<TraitRating<T>>,
)
