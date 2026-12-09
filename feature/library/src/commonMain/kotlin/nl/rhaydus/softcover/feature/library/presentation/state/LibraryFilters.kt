package nl.rhaydus.softcover.feature.library.presentation.state

import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import nl.rhaydus.softcover.core.domain.model.ShelfFilters
import nl.rhaydus.softcover.core.domain.model.UserTag

internal data class LibraryFilters(
    val hardcoverTags: TagSelection<HardcoverTagKey> = TagSelection(),
    val yourTags: TagSelection<UserTagKey> = TagSelection(),
    val formats: ImmutableSet<String> = persistentSetOf(),
    val releaseYears: ImmutableSet<Int> = persistentSetOf(),
    /** Single-select year-finished facet, offered on the Read tab only. */
    val readYear: Int? = null,
    val owned: Boolean? = null,
    val ratingMin: Double? = null,
) {
    val isEmpty: Boolean
        get() = hardcoverTags.isEmpty &&
            yourTags.isEmpty &&
            formats.isEmpty() &&
            releaseYears.isEmpty() &&
            readYear == null &&
            owned == null &&
            ratingMin == null

    fun toShelfFilters(): ShelfFilters = ShelfFilters(
        includedTagIds = hardcoverTags.included.mapTo(mutableSetOf()) { it.id },
        excludedTagIds = hardcoverTags.excluded.mapTo(mutableSetOf()) { it.id },
        includedUserTags = yourTags.included.mapTo(mutableSetOf()) { it.toUserTag() },
        excludedUserTags = yourTags.excluded.mapTo(mutableSetOf()) { it.toUserTag() },
        formats = formats,
        releaseYears = releaseYears,
        readYear = readYear,
        owned = owned,
        ratingMin = ratingMin,
    )
}

private fun UserTagKey.toUserTag(): UserTag = UserTag(
    name = name,
    category = category,
)
