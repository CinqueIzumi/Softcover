package nl.rhaydus.softcover.feature.book_detail.presentation.state

import nl.rhaydus.softcover.core.domain.model.NewRecommender
import nl.rhaydus.softcover.core.domain.model.RecommendationPick

internal data class RecommendationsSave(
    val picks: List<RecommendationPick>,
    val unpickedPeople: List<NewRecommender>,
)
