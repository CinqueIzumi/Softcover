package nl.rhaydus.softcover.feature.book_detail.presentation.collector

import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendDraft

internal data class RecommendSheetSnapshot(
    val bookTitle: String?,
    val draft: RecommendDraft?,
    val recommenders: List<Recommender>,
    val counts: Map<Long, Int>,
)
