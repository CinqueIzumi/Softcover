package nl.rhaydus.softcover.core.database.model

data class StatsBookRow(
    val bookId: Int,
    val title: String,
    val releaseYear: Int,
    val readingFormatId: Int?,
    val language: String?,
)
