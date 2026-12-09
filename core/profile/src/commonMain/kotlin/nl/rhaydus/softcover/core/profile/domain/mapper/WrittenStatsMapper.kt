package nl.rhaydus.softcover.core.profile.domain.mapper

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.ReviewDocument
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.domain.model.UserBookReview
import nl.rhaydus.softcover.core.domain.model.isBlank
import nl.rhaydus.softcover.core.domain.model.wordCount
import nl.rhaydus.softcover.core.personal.domain.model.QuoteTally
import nl.rhaydus.softcover.core.personal.domain.model.QuotedBook
import nl.rhaydus.softcover.core.profile.domain.model.MostQuotedBook
import nl.rhaydus.softcover.core.profile.domain.model.WrittenStats
import kotlin.time.Instant

internal fun toWrittenStats(
    reviews: List<UserBookReview>,
    quoteTally: QuoteTally,
    range: StatsRange,
): WrittenStats {
    val counted: List<ReviewDocument> = reviews.mapNotNull { it.countedReview(range) }

    return WrittenStats(
        reviewCount = counted.size,
        reviewWordCount = counted.sumOf { it.wordCount() },
        quoteCount = quoteTally.quoteCount,
        quotedBookCount = quoteTally.quotedBookCount,
        mostQuoted = null,
    )
}

internal fun StatsRange.toInstantWindow(timeZone: TimeZone): OpenEndRange<Instant> = when (this) {
    StatsRange.Unbounded -> Instant.DISTANT_PAST..<Instant.DISTANT_FUTURE

    is StatsRange.Bounded -> start.atStartOfDayIn(timeZone)..<endInclusive
        .plus(
            1,
            DateTimeUnit.DAY,
        )
        .atStartOfDayIn(timeZone)
}

internal fun QuotedBook.toMostQuotedBook(book: Book): MostQuotedBook = MostQuotedBook(
    book = book,
    quoteCount = quoteCount,
    firstQuote = firstQuote,
)

// reviewedAt is naive (the optimistic stamp is date-only, the server's carries a time), so the date part
// is read as written, never shifted through a timezone.
private fun UserBookReview.countedReview(range: StatsRange): ReviewDocument? {
    if (review.isBlank()) return null

    if (range is StatsRange.Unbounded) return review

    val reviewedOn: LocalDate = reviewedAt
        ?.substringBefore('T')
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: return null

    return review.takeIf { range.contains(reviewedOn) }
}
