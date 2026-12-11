package nl.rhaydus.softcover.feature.library.presentation.state

import nl.rhaydus.softcover.core.domain.model.ShelfQuery

internal data class ShelfRequest(
    val source: ShelfSource,
    val query: ShelfQuery,
)
