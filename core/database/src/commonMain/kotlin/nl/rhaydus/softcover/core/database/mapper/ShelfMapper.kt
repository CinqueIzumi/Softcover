package nl.rhaydus.softcover.core.database.mapper

import nl.rhaydus.softcover.core.database.model.ShelfBookFull
import nl.rhaydus.softcover.core.database.model.ShelfStatsRow
import nl.rhaydus.softcover.core.database.model.ShelfSummaryRow
import nl.rhaydus.softcover.core.database.model.ShelfTagCountRow
import nl.rhaydus.softcover.core.database.model.ShelfUserTagCountRow
import nl.rhaydus.softcover.core.domain.model.BookDeadline
import nl.rhaydus.softcover.core.domain.model.ShelfBook
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.core.domain.model.ShelfStats
import nl.rhaydus.softcover.core.domain.model.Tag
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.UserTag

fun ShelfBookFull.toModel(deadline: BookDeadline?): ShelfBook = ShelfBook(
    book = book.toModel(),
    deadline = deadline,
    userTags = userTags.toSortedModels(),
)

fun ShelfStatsRow.toModel(): ShelfStats = ShelfStats(
    itemCount = itemCount,
    totalPages = totalPages,
)

internal fun shelfFacetsOf(
    tags: List<ShelfTagCountRow>,
    userTags: List<ShelfUserTagCountRow>,
    formats: List<String>,
    releaseYears: List<Int>,
    readYearsAndSummary: Pair<List<Int>, ShelfSummaryRow>,
): ShelfFacets = ShelfFacets(
    tags = tags.map { row ->
        Tag(
            id = row.id,
            name = row.name,
            category = TagCategory.fromName(row.category),
            count = row.count,
        )
    },
    userTags = userTags.map { row ->
        UserTag(
            name = row.name,
            category = TagCategory.fromName(row.category),
            count = row.count,
        )
    },
    formats = formats,
    releaseYears = releaseYears,
    readYears = readYearsAndSummary.first,
    hasOwned = readYearsAndSummary.second.hasOwned,
    maxRating = readYearsAndSummary.second.maxRating,
    hasInProgress = readYearsAndSummary.second.hasInProgress,
    hasFinished = readYearsAndSummary.second.hasFinished,
    hasDeadline = readYearsAndSummary.second.hasDeadline,
)
