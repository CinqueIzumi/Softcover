package nl.rhaydus.softcover.core.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

data class Book(
    val id: Int,
    val canonicalId: Int? = null,
    val bookTitle: String,
    val editions: List<BookEdition>,
    val defaultEdition: BookEdition?,
    val rating: Double,
    val headline: String = "",
    val description: String,
    val releaseYear: Int,
    val releaseDate: LocalDate? = null,
    val pages: Int? = null,
    val coverUrl: String,
    val authors: List<Author>,

    /** Contributors in [authors] credited only in another role, such as translator or narrator. */
    val nonPrimaryAuthorIds: Set<Int> = emptySet(),
    val usersCount: Int,
    val ratingsCount: Int,
    val bookSeries: BookSeries?,
    val positionsInSeries: List<Double>,
    val seriesMemberships: List<SeriesMembership> = emptyList(),
    val isCompilation: Boolean,
    val tags: List<Tag> = emptyList(),

    val userBook: UserBook?,
) {
    val primaryAuthors: List<Author>
        get() = authors.filter { it.id !in nonPrimaryAuthorIds }

    val currentRead: UserBookRead?
        get() = userBook?.currentRead

    val status: BookStatus
        get() = userBook?.status ?: BookStatus.None

    val isPaused: Boolean
        get() = status == BookStatus.Paused

    val isUnreleased: Boolean
        get() {
            val release = releaseDate ?: return false

            return release > Clock.System.todayIn(TimeZone.currentSystemDefault())
        }

    val readerEdition: BookEdition?
        get() = editions.firstOrNull { it.id == userBook?.editionId }

    val ownEdition: BookEdition?
        get() = readerEdition ?: editions.filter { it.owned }.minByOrNull { it.id }

    val displayTitle: String
        get() = titleIn(ownEdition)

    fun titleIn(edition: BookEdition?): String = edition?.title?.takeIf { it.isNotBlank() } ?: bookTitle

    fun authorsIn(edition: BookEdition?): String = edition?.authorString?.takeIf { it.isNotBlank() }
        ?: authors.joinToString(", ") { it.name }

    val currentEdition: BookEdition?
        get() = ownEdition
            ?: defaultEdition
            ?: editions.firstOrNull()

    /** Author names for display, falling back to the book's own authors when no edition is known. */
    val authorString: String
        get() = authorsIn(currentEdition)

    val firstPositionInSeries: Double?
        get() = positionsInSeries.firstOrNull()

    val lastPositionInSeries: Double?
        get() = positionsInSeries.lastOrNull()

    val seriesText: String?
        get() {
            val series = bookSeries ?: return null

            val display = positionInSeriesDisplay ?: return series.name

            return "#$display of ${series.amountOfBooks} in ${series.name}"
        }

    val positionInSeriesDisplay: String?
        get() = positionsInSeries.toPositionDisplay()
}
