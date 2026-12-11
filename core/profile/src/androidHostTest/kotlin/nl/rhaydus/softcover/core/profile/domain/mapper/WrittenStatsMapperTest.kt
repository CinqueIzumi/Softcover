package nl.rhaydus.softcover.core.profile.domain.mapper

import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import nl.rhaydus.softcover.core.domain.model.ReviewDocument
import nl.rhaydus.softcover.core.domain.model.ReviewParagraph
import nl.rhaydus.softcover.core.domain.model.ReviewRun
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.domain.model.UserBookReview
import nl.rhaydus.softcover.core.personal.domain.model.QuoteTally
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class WrittenStatsMapperTest {
    private val utc = TimeZone.UTC
    private val june = StatsRange.Bounded(
        start = LocalDate(
            2024,
            6,
            1,
        ),
        endInclusive = LocalDate(
            2024,
            6,
            30,
        ),
    )

    private fun review(vararg paragraphs: String) = ReviewDocument(
        paragraphs = paragraphs.map { ReviewParagraph(runs = listOf(ReviewRun(it))) },
    )

    private fun reviewed(
        id: Int,
        reviewedAt: String?,
        review: ReviewDocument = review("one two three"),
    ) = UserBookReview(
        bookId = id,
        review = review,
        reviewedAt = reviewedAt,
    )

    private fun stats(
        reviews: List<UserBookReview> = emptyList(),
        range: StatsRange = june,
    ) = toWrittenStats(
        reviews = reviews,
        quoteTally = QuoteTally(
            quoteCount = 0,
            quotedBookCount = 0,
        ),
        range = range,
    )

    @Nested
    inner class Reviews {
        @Test
        fun `excludes blank reviews`() {
            // ----- Arrange -----
            val reviews = listOf(
                reviewed(
                    id = 2,
                    reviewedAt = "2024-06-10",
                    review = review("  "),
                ),
                reviewed(
                    id = 3,
                    reviewedAt = "2024-06-10",
                    review = ReviewDocument.EMPTY,
                ),
            )

            // ----- Act -----
            val result = stats(reviews = reviews)

            // ----- Assert -----
            result.reviewCount shouldBe 0
            result.reviewWordCount shouldBe 0
        }

        @Test
        fun `parses date-only and date-time reviewedAt and excludes dates outside the range`() {
            // ----- Arrange -----
            val reviews = listOf(
                reviewed(
                    id = 1,
                    reviewedAt = "2024-06-01",
                ),
                reviewed(
                    id = 2,
                    reviewedAt = "2024-06-30T23:59:59",
                ),
                reviewed(
                    id = 3,
                    reviewedAt = "2024-07-01T00:00:00",
                ),
                reviewed(
                    id = 4,
                    reviewedAt = "2024-05-31",
                ),
            )

            // ----- Act -----
            val result = stats(reviews = reviews)

            // ----- Assert -----
            result.reviewCount shouldBe 2
        }

        @Test
        fun `a null or unparsable reviewedAt counts only under Unbounded`() {
            // ----- Arrange -----
            val reviews = listOf(
                reviewed(
                    id = 1,
                    reviewedAt = null,
                ),
                reviewed(
                    id = 2,
                    reviewedAt = "not a date",
                ),
            )

            // ----- Act -----
            val bounded = stats(reviews = reviews)

            val unbounded = stats(
                reviews = reviews,
                range = StatsRange.Unbounded,
            )

            // ----- Assert -----
            bounded.reviewCount shouldBe 0
            unbounded.reviewCount shouldBe 2
        }

        @Test
        fun `sums words over the counted reviews only`() {
            // ----- Arrange -----
            val reviews = listOf(
                reviewed(
                    id = 1,
                    reviewedAt = "2024-06-10",
                    review = review(
                        "one two",
                        "three",
                    ),
                ),
                reviewed(
                    id = 2,
                    reviewedAt = "2024-06-11",
                    review = review("four five six seven"),
                ),
                reviewed(
                    id = 3,
                    reviewedAt = "2023-01-01",
                    review = review("ignored words here"),
                ),
            )

            // ----- Act -----
            val result = stats(reviews = reviews)

            // ----- Assert -----
            result.reviewCount shouldBe 2
            result.reviewWordCount shouldBe 7
        }
    }

    @Nested
    inner class InstantWindow {
        @Test
        fun `a bounded range runs from the first day's local midnight to the midnight after its last day`() {
            // ----- Arrange -----
            val amsterdam = TimeZone.of("Europe/Amsterdam")

            // ----- Act -----
            val window = june.toInstantWindow(timeZone = amsterdam)

            // ----- Assert -----
            window.start shouldBe Instant.parse("2024-05-31T22:00:00Z")
            window.endExclusive shouldBe Instant.parse("2024-06-30T22:00:00Z")
        }

        @Test
        fun `a quote near midnight lands on the local day`() {
            // ----- Arrange -----
            val juneFirst = StatsRange.Bounded(
                start = LocalDate(
                    2024,
                    6,
                    1,
                ),
                endInclusive = LocalDate(
                    2024,
                    6,
                    1,
                ),
            )

            // ----- Act -----
            val amsterdam = juneFirst.toInstantWindow(timeZone = TimeZone.of("Europe/Amsterdam"))
            val newYork = juneFirst.toInstantWindow(timeZone = TimeZone.of("America/New_York"))

            // ----- Assert -----
            (Instant.parse("2024-05-31T23:30:00Z") in amsterdam) shouldBe true
            (Instant.parse("2024-06-01T01:00:00Z") in newYork) shouldBe false
        }

        @Test
        fun `an unbounded range covers every instant`() {
            // ----- Arrange -----
            val range = StatsRange.Unbounded

            // ----- Act -----
            val window = range.toInstantWindow(timeZone = utc)

            // ----- Assert -----
            (Instant.fromEpochMilliseconds(0) in window) shouldBe true
            (Instant.parse("2999-01-01T00:00:00Z") in window) shouldBe true
        }
    }
}
