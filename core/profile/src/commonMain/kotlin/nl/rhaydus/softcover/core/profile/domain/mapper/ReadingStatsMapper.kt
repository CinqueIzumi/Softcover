package nl.rhaydus.softcover.core.profile.domain.mapper

import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.domain.model.Author
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.ReadHistory
import nl.rhaydus.softcover.core.domain.model.StatsBook
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.UserTag
import nl.rhaydus.softcover.core.profile.domain.model.AuthorRanking
import nl.rhaydus.softcover.core.profile.domain.model.FormatSplit
import nl.rhaydus.softcover.core.profile.domain.model.LongestBook
import nl.rhaydus.softcover.core.profile.domain.model.OwnTagCount
import nl.rhaydus.softcover.core.profile.domain.model.RatingBand
import nl.rhaydus.softcover.core.profile.domain.model.RatingsDistribution
import nl.rhaydus.softcover.core.profile.domain.model.ReadingStats
import kotlin.math.roundToInt

private const val RATING_BUCKET_COUNT = 9
private const val RATING_BUCKET_STEP = 0.5
private const val RATING_BUCKET_FLOOR = 1.0
private const val TOP_AUTHOR_COUNT = 5

/**
 * Aggregates the books of [this] that fall in [range]. Under [StatsRange.Bounded] a book without a
 * finish date is left out; under [StatsRange.Unbounded] it counts like any other.
 */
internal fun List<StatsBook>.toReadingStats(
    range: StatsRange,
    userTagsByBookId: Map<Int, List<UserTag>>,
    booksById: Map<Int, Book>,
): ReadingStats {
    val inRange = filter { it.isFinishedIn(range) }

    return ReadingStats(
        booksRead = inRange.size,
        genres = inRange.toGenreBreakdown(userTagsByBookId),
        ratings = inRange.toRatingsDistribution(),
        topAuthors = inRange.rankAuthors().mapNotNull { it.toAuthorRanking(booksById) },
        formatSplit = inRange.toFormatSplit(),
        longestBook = inRange.longestBook()?.let { longest ->
            booksById[longest.bookId]?.let {
                LongestBook(
                    book = it,
                    pages = longest.statsPages(),
                )
            }
        },
        ownTags = inRange.toOwnTagCounts(userTagsByBookId),
    )
}

internal fun ReadHistory.statsPages(): Int = pages ?: 0

internal fun StatsBook.statsPages(): Int = history.statsPages()

/** The ids of the books [toReadingStats] renders for [range]: the longest book and each top author's lead book. */
internal fun List<StatsBook>.renderedBookIds(range: StatsRange): List<Int> {
    val inRange = filter { it.isFinishedIn(range) }

    return listOfNotNull(inRange.longestBook()?.bookId) + inRange.rankAuthors().map { it.leadBook.bookId }
}

/**
 * The book with the most pages; a tie goes to the later finish (none ranks last), then the higher
 * book id. Null when no book has a known page count.
 */
internal fun List<StatsBook>.longestBook(): StatsBook? = filter { it.statsPages() > 0 }
    .maxWithOrNull(
        compareBy<StatsBook> { it.statsPages() }
            .thenBy(nullsFirst()) { it.history.finishDate }
            .thenBy { it.bookId },
    )

private fun List<StatsBook>.toFormatSplit(): FormatSplit {
    val formats = map { it.readingFormat }

    return FormatSplit(
        counts = formats.filterNotNull().groupingBy { it }.eachCount(),
        unknownCount = formats.count { it == null },
    )
}

internal fun StatsBook.isFinishedIn(range: StatsRange): Boolean = when (range) {
    StatsRange.Unbounded -> true
    is StatsRange.Bounded -> history.finishDate?.let { it in range } == true
}

private fun List<StatsBook>.toRatingsDistribution(): RatingsDistribution {
    val ratings = mapNotNull { it.history.rating }
    val average = if (ratings.isEmpty()) 0.0 else ratings.average()
    val buckets = ratings.toHalfStarBuckets()

    return RatingsDistribution(
        average = average,
        totalRatings = ratings.size,
        halfStarBuckets = buckets,
        band = RatingBand.classify(
            halfStarBuckets = buckets,
            average = average,
            totalRatings = ratings.size,
        ),
    )
}

// The rating scale has ten values (0.5..5.0) but the histogram nine buckets (1.0..5.0), so a 0.5
// rating folds into the 1.0 bucket.
private fun List<Double>.toHalfStarBuckets(): List<Int> {
    val buckets = MutableList(RATING_BUCKET_COUNT) { 0 }

    forEach { rating ->
        val index = ((rating - RATING_BUCKET_FLOOR) / RATING_BUCKET_STEP)
            .roundToInt()
            .coerceIn(
                0,
                RATING_BUCKET_COUNT - 1,
            )

        buckets[index]++
    }

    return buckets
}

// Names are matched exactly, so a row lines up with the library's (category, name) filter key; a name
// repeated on one book counts once. Ties order by lowercase name, then by name, as the library list does.
private fun List<StatsBook>.toOwnTagCounts(userTagsByBookId: Map<Int, List<UserTag>>): List<OwnTagCount> = flatMap { book ->
    userTagsByBookId[book.bookId].orEmpty()
        .filter { it.category == TagCategory.TAG }
        .map { it.name }
        .distinct()
}.groupingBy { it }
    .eachCount()
    .map { (name, bookCount) ->
        OwnTagCount(
            name = name,
            bookCount = bookCount,
        )
    }
    .sortedWith(
        compareByDescending<OwnTagCount> { it.bookCount }
            .thenBy { it.name.lowercase() }
            .thenBy { it.name },
    )

private class RankedAuthor(
    val author: Author,
    val booksRead: Int,
    val averageRating: Double?,
    val leadBook: StatsBook,
)

private fun RankedAuthor.toAuthorRanking(booksById: Map<Int, Book>): AuthorRanking? = booksById[leadBook.bookId]?.let {
    AuthorRanking(
        author = author,
        booksRead = booksRead,
        averageRating = averageRating,
        leadBook = it,
    )
}

private fun List<StatsBook>.rankAuthors(): List<RankedAuthor> {
    val booksByAuthor = flatMap { book -> book.primaryAuthors.map { it to book } }
        .groupBy { it.first.id }

    return booksByAuthor.values
        .map { pairs ->
            val books = pairs.map { it.second }.distinctBy { it.bookId }
            val ratings = books.mapNotNull { it.history.rating }

            RankedAuthor(
                author = pairs.first().first,
                booksRead = books.size,
                averageRating = if (ratings.isEmpty()) null else ratings.average(),
                leadBook = books
                    .sortedWith(
                        compareBy<StatsBook, LocalDate?>(nullsLast(reverseOrder())) { it.history.finishDate }
                            .thenBy { it.title }
                            .thenBy { it.bookId },
                    )
                    .first(),
            )
        }
        .sortedWith(
            compareByDescending<RankedAuthor> { it.booksRead }
                .thenBy(nullsLast(reverseOrder())) { it.averageRating }
                .thenBy(nullsLast(reverseOrder())) { it.leadBook.history.finishDate }
                .thenBy { it.author.name },
        )
        .take(TOP_AUTHOR_COUNT)
}
