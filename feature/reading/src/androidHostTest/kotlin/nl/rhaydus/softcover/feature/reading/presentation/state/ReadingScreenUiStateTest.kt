package nl.rhaydus.softcover.feature.reading.presentation.state

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import nl.rhaydus.softcover.core.component.callout.BannerUiModel
import nl.rhaydus.softcover.core.component.callout.BannerVariant
import nl.rhaydus.softcover.core.component.deadline.DeadlineSummaryUiModel
import nl.rhaydus.softcover.core.component.header.PageMastheadSize
import nl.rhaydus.softcover.core.component.header.PageMastheadUiModel
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.statistic.StatNumberFormat
import nl.rhaydus.softcover.core.component.statistic.StatNumberSuffix
import nl.rhaydus.softcover.core.component.statistic.StatNumberUiModel
import nl.rhaydus.softcover.core.component.statistic.StatNumberVariant
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.InProgressSummary
import nl.rhaydus.softcover.core.domain.model.ShelfBook
import nl.rhaydus.softcover.feature.reading.presentation.mapper.FEATURED_STAND_IN_BOOK
import nl.rhaydus.softcover.feature.reading.presentation.mapper.toFeaturedBookUiModel
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ReadingScreenUiStateTest {
    private fun shelf(book: Book): ShelfBook = ShelfBook(
        book = book,
        deadline = null,
        userTags = emptyList(),
    )

    private fun book(id: Int): Book = FEATURED_STAND_IN_BOOK.copy(
        id = id,
        bookTitle = "Title $id",
    )

    private fun loadedHeader(): SectionHeaderUiModel = SectionHeaderUiModel.Section(eyebrow = "Loaded eyebrow")

    private fun loadedProgress(): FeaturedProgressUiModel = FeaturedProgressUiModel(
        percent = StatNumberUiModel(
            value = 12.0,
            format = StatNumberFormat.Plain,
            variant = StatNumberVariant.Headline,
            suffix = StatNumberSuffix.Fixed("%"),
        ),
        pageLead = StatNumberUiModel(
            value = 40.0,
            format = StatNumberFormat.Plain,
            variant = StatNumberVariant.BodyStrong,
            prefix = "Page ",
        ),
        pageTail = " of 330",
        fraction = 0.12f,
    )

    private fun loadedDeadlineSummary(): DeadlineSummaryUiModel = DeadlineSummaryUiModel(
        text = "28 Aug • 18 pages/day",
    )

    private fun loadedNudge(): BannerUiModel = BannerUiModel(
        message = "Read 24 pages today to stay on pace.",
        variant = BannerVariant.Editorial,
        visible = true,
    )

    @Nested
    inner class FeaturedBook {
        @Test
        fun `is the loading stand-in while there is no featured book`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                featured = null,
                isLoading = false,
            )

            // ----- Act & Assert -----
            state.featuredBook shouldBe FEATURED_STAND_IN_BOOK
        }

        @Test
        fun `is the loading stand-in while loading even when there is a featured book`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                featured = shelf(book(5)),
                isLoading = true,
            )

            // ----- Act & Assert -----
            state.featuredBook shouldBe FEATURED_STAND_IN_BOOK
        }

        @Test
        fun `is the featured book once loaded`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                featured = shelf(book(5)),
                isLoading = false,
            )

            // ----- Act & Assert -----
            state.featuredBook.id shouldBe 5
        }
    }

    @Nested
    inner class IsLoadingFeatured {
        @Test
        fun `is true while there is no featured book`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                featured = null,
                isLoading = false,
            )

            // ----- Act & Assert -----
            state.isLoadingFeatured shouldBe true
        }

        @Test
        fun `is true while loading even when there is a book`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                featured = shelf(book(1)),
                isLoading = true,
            )

            // ----- Act & Assert -----
            state.isLoadingFeatured shouldBe true
        }

        @Test
        fun `is false once loaded with a book`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                featured = shelf(book(1)),
                isLoading = false,
            )

            // ----- Act & Assert -----
            state.isLoadingFeatured shouldBe false
        }
    }

    @Nested
    inner class VisibleMasthead {
        @Test
        fun `is a loading stand-in while loading even when built`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                isLoading = true,
                masthead = PageMastheadUiModel(title = "Built"),
            )

            // ----- Act & Assert -----
            state.visibleMasthead.isLoading shouldBe true
            state.visibleMasthead.title.shouldBeNull()
        }

        @Test
        fun `is a loading stand-in when not loading but not yet built`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                isLoading = false,
                masthead = null,
            )

            // ----- Act & Assert -----
            state.visibleMasthead.isLoading shouldBe true
            state.visibleMasthead.title.shouldBeNull()
        }

        @Test
        fun `is the built masthead once loaded`() {
            // ----- Arrange -----
            val built = PageMastheadUiModel(title = "Built")

            val state = ReadingScreenUiState(
                isLoading = false,
                masthead = built,
            )

            // ----- Act & Assert -----
            state.visibleMasthead shouldBe built
        }
    }

    @Nested
    inner class VisibleCompactMasthead {
        @Test
        fun `is a loading stand-in while loading even when built`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                isLoading = true,
                compactMasthead = PageMastheadUiModel(
                    title = "Built",
                    size = PageMastheadSize.Compact,
                ),
            )

            // ----- Act & Assert -----
            state.visibleCompactMasthead.isLoading shouldBe true
            state.visibleCompactMasthead.title.shouldBeNull()
        }

        @Test
        fun `is a loading stand-in when not loading but not yet built`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                isLoading = false,
                compactMasthead = null,
            )

            // ----- Act & Assert -----
            state.visibleCompactMasthead.isLoading shouldBe true
            state.visibleCompactMasthead.size shouldBe PageMastheadSize.Compact
        }

        @Test
        fun `is the built compact masthead once loaded`() {
            // ----- Arrange -----
            val built = PageMastheadUiModel(
                title = "Built",
                size = PageMastheadSize.Compact,
            )

            val state = ReadingScreenUiState(
                isLoading = false,
                compactMasthead = built,
            )

            // ----- Act & Assert -----
            state.visibleCompactMasthead shouldBe built
        }
    }

    @Nested
    inner class HasAlsoReading {
        @Test
        fun `is true while loading even with a single book`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                isLoading = true,
                readingSummary = InProgressSummary(
                    bookCount = 1,
                    averageProgress = null,
                ),
            )

            // ----- Act & Assert -----
            state.hasAlsoReading shouldBe true
        }

        @Test
        fun `is false once loaded with only the featured book`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                isLoading = false,
                readingSummary = InProgressSummary(
                    bookCount = 1,
                    averageProgress = null,
                ),
            )

            // ----- Act & Assert -----
            state.hasAlsoReading shouldBe false
        }

        @Test
        fun `is true once loaded with a book beside the featured one`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                isLoading = false,
                readingSummary = InProgressSummary(
                    bookCount = 2,
                    averageProgress = null,
                ),
            )

            // ----- Act & Assert -----
            state.hasAlsoReading shouldBe true
        }
    }

    @Nested
    inner class VisibleAlsoReadingHeader {
        @Test
        fun `is a loading stand-in while loading even when set`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                isLoading = true,
                alsoReadingHeader = loadedHeader(),
            )

            // ----- Act & Assert -----
            state.visibleAlsoReadingHeader.shouldBeInstanceOf<SectionHeaderUiModel.Section>().isLoading shouldBe true
        }

        @Test
        fun `is the real header once loaded`() {
            // ----- Arrange -----
            val header = loadedHeader()

            val state = ReadingScreenUiState(
                isLoading = false,
                alsoReadingHeader = header,
            )

            // ----- Act & Assert -----
            state.visibleAlsoReadingHeader shouldBe header
        }
    }

    @Nested
    inner class VisibleFeaturedBookModel {
        private fun loadedModel(): FeaturedBookUiModel = FeaturedBookUiModel(
            id = 42,
            title = "Loaded title",
            seriesText = null,
            authors = "Loaded Author",
            isAudiobook = false,
        )

        @Test
        fun `is the stand-in model while loading even when set`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                isLoading = true,
                featuredBookModel = loadedModel(),
            )

            // ----- Act -----
            val result = state.visibleFeaturedBookModel

            // ----- Assert -----
            result shouldBe FEATURED_STAND_IN_BOOK.toFeaturedBookUiModel()
        }

        @Test
        fun `is the stand-in model when loaded but there is no featured book`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                isLoading = false,
                featuredBookModel = null,
            )

            // ----- Act -----
            val result = state.visibleFeaturedBookModel

            // ----- Assert -----
            result shouldBe FEATURED_STAND_IN_BOOK.toFeaturedBookUiModel()
        }

        @Test
        fun `is the real model once loaded`() {
            // ----- Arrange -----
            val model = loadedModel()

            val state = ReadingScreenUiState(
                isLoading = false,
                featuredBookModel = model,
            )

            // ----- Act -----
            val result = state.visibleFeaturedBookModel

            // ----- Assert -----
            result shouldBe model
        }
    }

    @Nested
    inner class VisibleFeaturedProgress {
        @Test
        fun `is the loading stand-in while loading even when set`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                isLoading = true,
                featuredProgress = loadedProgress(),
            )

            // ----- Act & Assert -----
            state.visibleFeaturedProgress shouldBe FeaturedProgressUiModel.Loading
        }

        @Test
        fun `is the real progress once loaded`() {
            // ----- Arrange -----
            val progress = loadedProgress()

            val state = ReadingScreenUiState(
                isLoading = false,
                featuredProgress = progress,
            )

            // ----- Act & Assert -----
            state.visibleFeaturedProgress shouldBe progress
        }
    }

    @Nested
    inner class VisibleFeaturedDeadlineSummary {
        @Test
        fun `is null while loading even when set`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                isLoading = true,
                featuredDeadlineSummary = loadedDeadlineSummary(),
            )

            // ----- Act & Assert -----
            state.visibleFeaturedDeadlineSummary.shouldBeNull()
        }

        @Test
        fun `is the real summary once loaded`() {
            // ----- Arrange -----
            val summary = loadedDeadlineSummary()

            val state = ReadingScreenUiState(
                isLoading = false,
                featuredDeadlineSummary = summary,
            )

            // ----- Act & Assert -----
            state.visibleFeaturedDeadlineSummary shouldBe summary
        }
    }

    @Nested
    inner class VisibleFeaturedPaceNudge {
        @Test
        fun `is null while loading even when set`() {
            // ----- Arrange -----
            val state = ReadingScreenUiState(
                isLoading = true,
                featuredPaceNudge = loadedNudge(),
            )

            // ----- Act & Assert -----
            state.visibleFeaturedPaceNudge.shouldBeNull()
        }

        @Test
        fun `is the real nudge once loaded`() {
            // ----- Arrange -----
            val nudge = loadedNudge()

            val state = ReadingScreenUiState(
                isLoading = false,
                featuredPaceNudge = nudge,
            )

            // ----- Act & Assert -----
            state.visibleFeaturedPaceNudge shouldBe nudge
        }
    }
}
