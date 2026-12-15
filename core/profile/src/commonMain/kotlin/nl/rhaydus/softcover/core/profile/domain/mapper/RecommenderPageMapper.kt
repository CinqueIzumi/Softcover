package nl.rhaydus.softcover.core.profile.domain.mapper

import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.ReadHistory
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.profile.domain.model.RecommendedBook
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderPage
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord

private const val MIN_RATED_FOR_AVERAGE = 3

private val stillOnYourListStatuses = setOf(BookStatus.WantToRead, BookStatus.Reading, BookStatus.Paused)

internal fun List<BookRecommendation>.toLibraryPicks(books: List<Book>): List<RecommendedBook> {
    val booksById = books.associateBy { it.id }

    return mapNotNull { recommendation ->
        val book = booksById[recommendation.bookId]

        if (book == null || book.status == BookStatus.None) {
            null
        } else {
            RecommendedBook(
                book = book,
                note = recommendation.note,
                rating = book.userBook?.rating,
            )
        }
    }
}

internal fun List<RecommendedBook>.toRecommenderRecord(): RecommenderRecord = recommenderRecordOf(
    picks = map { it.book.status to it.rating },
)

internal fun List<BookRecommendation>.toRecommenderRecord(shelf: Map<Int, ReadHistory>): RecommenderRecord {
    val picks = mapNotNull { recommendation ->
        shelf[recommendation.bookId]
            ?.takeIf { it.status != BookStatus.None }
            ?.let { it.status to it.rating }
    }

    return recommenderRecordOf(picks = picks)
}

private fun recommenderRecordOf(picks: List<Pair<BookStatus, Double?>>): RecommenderRecord {
    val readPicks = picks.filter { (status, _) -> status == BookStatus.Read }

    val ratings = readPicks.mapNotNull { (_, rating) -> rating }

    return RecommenderRecord(
        recommended = picks.size,
        read = readPicks.size,
        averageRating = if (ratings.size >= MIN_RATED_FOR_AVERAGE) ratings.average() else null,
        stillOnYourList = picks.count { (status, _) -> status in stillOnYourListStatuses },
    )
}

internal fun toRecommenderPage(
    recommender: Recommender,
    picks: List<RecommendedBook>,
): RecommenderPage = RecommenderPage(
    recommender = recommender,
    record = picks.toRecommenderRecord(),
    stillOnYourList = picks
        .filter { it.book.status in stillOnYourListStatuses }
        .sortedByDescending { it.book.userBook?.dateAdded },
    read = picks
        .filter { it.book.status == BookStatus.Read }
        .sortedWith(
            compareByDescending<RecommendedBook> { it.rating }.thenBy { it.book.displayTitle },
        ),
    didNotFinish = picks
        .filter { it.book.status == BookStatus.DidNotFinish }
        .sortedByDescending { it.book.userBook?.dateAdded },
)
