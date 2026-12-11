package nl.rhaydus.softcover.core.domain.model

data class ShelfQuery(
    val sort: LibrarySortSettings,
    val search: String = "",
    val filters: ShelfFilters = ShelfFilters(),
)
