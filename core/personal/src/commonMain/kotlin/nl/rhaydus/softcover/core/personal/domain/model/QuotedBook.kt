package nl.rhaydus.softcover.core.personal.domain.model

import nl.rhaydus.softcover.core.domain.model.Quote

data class QuotedBook(
    val bookId: Int,
    val quoteCount: Int,
    val firstQuote: Quote,
)
