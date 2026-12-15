package nl.rhaydus.softcover.feature.explore.presentation.state

import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.domain.model.BookSeries
import nl.rhaydus.softcover.core.domain.preview.PreviewData
import nl.rhaydus.softcover.feature.explore.fixture.seriesSuggestion
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ExploreSheetScaffoldBuilderTest {
    @Nested
    inner class ContinueSeriesMenuSheetScaffoldFor {
        @Test
        fun `uses the suggesting series as eyebrow and the book title as headline`() {
            // ----- Arrange -----
            val suggestion = seriesSuggestion(
                book = PreviewData.baseBook.copy(
                    bookTitle = "The Final Empire",
                    bookSeries = BookSeries(
                        id = 2,
                        name = "Cosmere",
                        amountOfBooks = 30,
                    ),
                ),
                series = BookSeries(
                    id = 1,
                    name = "Mistborn Era",
                    amountOfBooks = 3,
                ),
            )

            // ----- Act -----
            val result = continueSeriesMenuSheetScaffoldFor(suggestion = suggestion)

            // ----- Assert -----
            result.header.shouldNotBeNull().section shouldBe SectionHeaderUiModel.Section(
                eyebrow = "Mistborn Era",
                headline = "The Final Empire",
            )
        }
    }
}
