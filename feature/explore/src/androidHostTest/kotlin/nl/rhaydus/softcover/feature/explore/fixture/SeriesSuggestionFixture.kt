package nl.rhaydus.softcover.feature.explore.fixture

import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookSeries
import nl.rhaydus.softcover.core.domain.model.SeriesMembership
import nl.rhaydus.softcover.core.domain.preview.PreviewData
import nl.rhaydus.softcover.feature.explore.domain.model.SeriesSuggestion

internal val SUGGESTING_SERIES = BookSeries(
    id = 300,
    name = "The Adventures of Tintin",
    amountOfBooks = 24,
)

internal fun seriesSuggestion(
    book: Book = PreviewData.baseBook,
    series: BookSeries = SUGGESTING_SERIES,
    positions: List<Double> = listOf(24.0),
): SeriesSuggestion = SeriesSuggestion(
    book = book,
    membership = SeriesMembership(
        series = series,
        positions = positions,
    ),
)
