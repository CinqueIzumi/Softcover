package nl.rhaydus.softcover.core.domain.model

data class BookListSummary(
    val id: Int,
    val name: String,
    val slug: String,
    val ranked: Boolean,
    val bookCount: Int,
) {
    val isOwned: Boolean
        get() = slug == OWNED_LIST_SLUG
}
