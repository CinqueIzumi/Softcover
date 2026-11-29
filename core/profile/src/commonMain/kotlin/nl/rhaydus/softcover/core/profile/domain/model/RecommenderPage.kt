package nl.rhaydus.softcover.core.profile.domain.model

import nl.rhaydus.softcover.core.domain.model.Recommender

data class RecommenderPage(
    val recommender: Recommender,
    val record: RecommenderRecord,
    val stillOnYourList: List<RecommendedBook>,
    val read: List<RecommendedBook>,
    val didNotFinish: List<RecommendedBook>,
)
