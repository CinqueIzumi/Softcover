package nl.rhaydus.softcover.core.profile.domain.model

import nl.rhaydus.softcover.core.domain.model.Recommender

data class RecommenderStanding(
    val recommender: Recommender,
    val record: RecommenderRecord,
)
