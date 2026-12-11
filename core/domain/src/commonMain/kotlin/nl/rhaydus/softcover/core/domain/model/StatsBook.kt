package nl.rhaydus.softcover.core.domain.model

data class StatsBook(
    val history: ReadHistory,
    val title: String,
    val releaseYear: Int,
    val primaryAuthors: List<Author>,
    val genres: List<Tag>,
    val readingFormat: ReadingFormat?,
    val language: String?,
) {
    val bookId: Int
        get() = history.bookId
}
