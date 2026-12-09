package nl.rhaydus.softcover.core.database.model

data class ListSummaryRow(
    val id: Int,
    val name: String,
    val slug: String,
    val ranked: Boolean,
    val bookCount: Int,
)
