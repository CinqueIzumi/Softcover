package nl.rhaydus.softcover.feature.explore.domain.model

import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.SeriesMembership

data class SeriesSuggestion(
    val book: Book,
    val membership: SeriesMembership,
)
