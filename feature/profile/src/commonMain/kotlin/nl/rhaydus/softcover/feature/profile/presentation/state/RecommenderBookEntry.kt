package nl.rhaydus.softcover.feature.profile.presentation.state

import nl.rhaydus.softcover.core.domain.model.Book

internal data class RecommenderBookEntry(
    val book: Book,
    val surface: String,
)
