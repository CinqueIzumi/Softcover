package nl.rhaydus.softcover.core.domain.model

data class ShelfFacets(
    val tags: List<Tag>,
    val userTags: List<UserTag>,
    val formats: List<String>,
    val releaseYears: List<Int>,
    val readYears: List<Int>,
    val hasOwned: Boolean,
    val maxRating: Double,
    val hasInProgress: Boolean,
    val hasFinished: Boolean,
    val hasDeadline: Boolean,
)
