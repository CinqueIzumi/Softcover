package nl.rhaydus.softcover.feature.book_detail.presentation.collector

import nl.rhaydus.softcover.feature.book_detail.presentation.state.HowItFeltDraft

internal data class HowItFeltSheetSnapshot(
    val bookTitle: String?,
    val draft: HowItFeltDraft?,
)
