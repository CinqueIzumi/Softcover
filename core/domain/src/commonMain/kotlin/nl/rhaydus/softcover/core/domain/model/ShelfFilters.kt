package nl.rhaydus.softcover.core.domain.model

data class ShelfFilters(
    val includedTagIds: Set<Int> = emptySet(),
    val excludedTagIds: Set<Int> = emptySet(),
    val includedUserTags: Set<UserTag> = emptySet(),
    val excludedUserTags: Set<UserTag> = emptySet(),
    val formats: Set<String> = emptySet(),
    val releaseYears: Set<Int> = emptySet(),
    val readYear: Int? = null,
    val owned: Boolean? = null,
    val ratingMin: Double? = null,
)
