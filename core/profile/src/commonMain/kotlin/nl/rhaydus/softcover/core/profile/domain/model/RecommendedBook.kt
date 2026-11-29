package nl.rhaydus.softcover.core.profile.domain.model

import nl.rhaydus.softcover.core.domain.model.Book

data class RecommendedBook(
    val book: Book,
    val note: String?,
    val rating: Double?,
)
