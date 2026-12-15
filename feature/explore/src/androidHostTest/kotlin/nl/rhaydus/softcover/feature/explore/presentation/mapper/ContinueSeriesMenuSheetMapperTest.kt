package nl.rhaydus.softcover.feature.explore.presentation.mapper

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeBlank
import nl.rhaydus.softcover.core.domain.model.BookSeries
import nl.rhaydus.softcover.core.domain.preview.PreviewData
import nl.rhaydus.softcover.feature.explore.fixture.seriesSuggestion
import nl.rhaydus.softcover.feature.explore.presentation.model.ContinueSeriesDismissalKind
import nl.rhaydus.softcover.feature.explore.presentation.state.continueSeriesMenuSheetScaffoldFor
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ContinueSeriesMenuSheetMapperTest {
    private val suggestion = seriesSuggestion(
        book = PreviewData.baseBook.copy(
            id = 3,
            bookTitle = "The Tombs of Atuan",
            bookSeries = BookSeries(
                id = 9,
                name = "Earthsea Audio",
                amountOfBooks = 6,
            ),
        ),
        series = BookSeries(
            id = 4,
            name = "Earthsea",
            amountOfBooks = 6,
        ),
    )

    @Nested
    inner class ContinueSeriesMenuSheetFor {
        @Test
        fun `offers hiding the book then the series that suggested it`() {
            // ----- Arrange -----
            val input = suggestion

            // ----- Act -----
            val options = continueSeriesMenuSheetFor(suggestion = input).options

            // ----- Assert -----
            options shouldHaveSize 2
            options[0].key shouldBe ContinueSeriesDismissalKind.THIS_BOOK
            options[1].key shouldBe ContinueSeriesDismissalKind.WHOLE_SERIES
            options[1].label shouldBe "Hide everything from Earthsea"
        }

        @Test
        fun `describes every option it offers`() {
            // ----- Arrange -----
            val input = suggestion

            // ----- Act -----
            val options = continueSeriesMenuSheetFor(suggestion = input).options

            // ----- Assert -----
            options.forEach { it.description.shouldNotBeBlank() }
        }

        @Test
        fun `carries the book id and the scaffold built for the suggestion`() {
            // ----- Arrange -----
            val input = suggestion

            // ----- Act -----
            val sheet = continueSeriesMenuSheetFor(suggestion = input)

            // ----- Assert -----
            sheet.bookId shouldBe 3
            sheet.scaffold shouldBe continueSeriesMenuSheetScaffoldFor(suggestion = input)
        }
    }
}
