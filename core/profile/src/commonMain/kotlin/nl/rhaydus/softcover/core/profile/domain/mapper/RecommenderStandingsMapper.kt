package nl.rhaydus.softcover.core.profile.domain.mapper

import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.ReadHistory
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderStanding

internal fun toRecommenderStandings(
    recommenders: List<Recommender>,
    recommendations: List<BookRecommendation>,
    histories: List<ReadHistory>,
): List<RecommenderStanding> {
    val picksByRecommender = recommendations.groupBy { it.recommenderId }

    val shelf = histories.associateBy { it.bookId }

    return recommenders
        .map { recommender ->
            RecommenderStanding(
                recommender = recommender,
                record = picksByRecommender[recommender.id].orEmpty().toRecommenderRecord(shelf = shelf),
            )
        }
        .sortedMostRecommendedFirst()
}

internal fun List<RecommenderStanding>.sortedMostRecommendedFirst(): List<RecommenderStanding> = sortedWith(
    compareByDescending<RecommenderStanding> { it.record.recommended }
        .thenBy { it.recommender.name.lowercase() },
)
