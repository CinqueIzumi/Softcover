package nl.rhaydus.softcover.core.profile.domain.mapper

import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderStanding

internal fun toRecommenderStandings(
    recommenders: List<Recommender>,
    recommendations: List<BookRecommendation>,
    books: List<Book>,
): List<RecommenderStanding> {
    val picksByRecommender = recommendations.groupBy { it.recommenderId }

    return recommenders
        .map { recommender ->
            RecommenderStanding(
                recommender = recommender,
                record = picksByRecommender[recommender.id].orEmpty()
                    .toLibraryPicks(books = books)
                    .toRecommenderRecord(),
            )
        }
        .sortedMostRecommendedFirst()
}

internal fun List<RecommenderStanding>.sortedMostRecommendedFirst(): List<RecommenderStanding> = sortedWith(
    compareByDescending<RecommenderStanding> { it.record.recommended }
        .thenBy { it.recommender.name.lowercase() },
)
