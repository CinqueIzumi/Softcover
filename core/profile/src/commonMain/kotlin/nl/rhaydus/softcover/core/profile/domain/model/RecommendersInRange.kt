package nl.rhaydus.softcover.core.profile.domain.model

import nl.rhaydus.softcover.core.domain.model.Recommender

/**
 * @property baseCount the library books read or added in the range, recommended or not.
 * @property recommendedBookCount the books among them with at least one recommender.
 * @property hasAnyRecommendation whether any recommendation exists in the library, in or out of the range.
 */
data class RecommendersInRange(
    val baseCount: Int,
    val recommendedBookCount: Int,
    val hasAnyRecommendation: Boolean,
    val people: List<RecommenderStanding>,
)

data class RecommenderStanding(
    val recommender: Recommender,
    val record: RecommenderRecord,
)
