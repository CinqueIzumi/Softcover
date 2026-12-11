package nl.rhaydus.softcover.feature.library.presentation.state

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.core.domain.model.ShelfFacets

private val RATING_BUCKETS = listOf(4.5, 4.0, 3.5, 3.0)

internal fun ShelfFacets.toFilterOptions(): LibraryFilterOptions = LibraryFilterOptions(
    hardcoverTags = tags.map { tag ->
        LibraryTagOption(
            key = HardcoverTagKey(
                id = tag.id,
                name = tag.name,
            ),
            category = tag.category,
            count = tag.count,
        )
    }.sortedForPicker(),
    yourTags = userTags.map { tag ->
        LibraryTagOption(
            key = UserTagKey(
                category = tag.category,
                name = tag.name,
            ),
            category = tag.category,
            count = tag.count,
        )
    }.sortedForPicker(),
    formats = formats.toImmutableList(),
    releaseYears = releaseYears.toImmutableList(),
    readYears = readYears.toImmutableList(),
    supportsOwnedFilter = hasOwned,
    ratingBuckets = RATING_BUCKETS.filter { it <= maxRating }.toImmutableList(),
)

private fun <K : TagKey> List<LibraryTagOption<K>>.sortedForPicker(): ImmutableList<LibraryTagOption<K>> = sortedWith(
    compareByDescending<LibraryTagOption<K>> { it.count }
        .thenBy { it.key.name.lowercase() },
).toImmutableList()
