package nl.rhaydus.softcover.core.profile.domain.mapper

import kotlinx.datetime.TimeZone
import nl.rhaydus.softcover.core.book.domain.model.ProgressUpdate
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderStanding
import nl.rhaydus.softcover.core.profile.domain.model.RecommendersInRange

internal fun toRecommendersInRange(
    books: List<Book>,
    updates: List<ProgressUpdate>,
    recommendations: List<BookRecommendation>,
    recommenders: List<Recommender>,
    range: StatsRange,
    timeZone: TimeZone,
): RecommendersInRange {
    val inLibrary = books.filter { it.status != BookStatus.None }

    val readIds = inLibrary
        .readInRange(
            range = range,
            updates = updates,
            timeZone = timeZone,
        )
        .map { it.id }
        .toSet()

    val inScope = inLibrary
        .distinctBy { it.id }
        .filter { book ->
            book.id in readIds || book.addedOnOrNull()?.let { it in range } == true
        }

    val scopeIds = inScope.map { it.id }.toSet()

    val recommenderIds = recommenders.map { it.id }.toSet()

    val libraryIds = inLibrary.map { it.id }.toSet()

    val picksByRecommender = recommendations
        .filter { it.bookId in scopeIds }
        .groupBy { it.recommenderId }

    val people = recommenders
        .mapNotNull { recommender ->
            val picks = picksByRecommender[recommender.id] ?: return@mapNotNull null

            RecommenderStanding(
                recommender = recommender,
                record = picks.toLibraryPicks(books = inScope).toRecommenderRecord(),
            )
        }
        .sortedMostRecommendedFirst()

    return RecommendersInRange(
        baseCount = inScope.size,
        recommendedBookCount = recommenders
            .flatMap { picksByRecommender[it.id].orEmpty() }
            .map { it.bookId }
            .toSet()
            .size,
        hasAnyRecommendation = recommendations.any { it.bookId in libraryIds && it.recommenderId in recommenderIds },
        people = people,
    )
}
