package nl.rhaydus.softcover.feature.profile.presentation.mapper

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.component.chart.ChartTone
import nl.rhaydus.softcover.core.domain.model.StatsScope
import nl.rhaydus.softcover.core.domain.model.StatsWindow
import nl.rhaydus.softcover.core.profile.domain.model.RatingBand
import nl.rhaydus.softcover.core.profile.domain.model.RatingsDistribution
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RatingsHistogramMapperTest {
    @Nested
    inner class RatingsChartUiModel {
        @Test
        fun `null ratings yield a loading model with nine columns`() {
            // ----- Arrange -----
            val ratings: RatingsDistribution? = null

            // ----- Act -----
            val result = ratingsChartUiModel(ratings)

            // ----- Assert -----
            result.isLoading shouldBe true
            result.columns shouldHaveSize 9
        }

        @Test
        fun `whole steps are labelled and Lead, half steps unlabelled and Fourth`() {
            // ----- Arrange -----
            val ratings = RatingsDistribution(halfStarBuckets = List(9) { 4 })

            // ----- Act -----
            val result = ratingsChartUiModel(ratings)

            // ----- Assert -----
            result.isLoading shouldBe false

            result.columns.map { it.label } shouldBe
                listOf("1★", null, "2★", null, "3★", null, "4★", null, "5★")

            result.columns.map { it.tone } shouldBe List(9) { index ->
                if (index % 2 == 0) ChartTone.Lead else ChartTone.Fourth
            }
        }

        @Test
        fun `zero count column is Fifth with no fraction`() {
            // ----- Arrange -----
            val ratings = RatingsDistribution(
                halfStarBuckets = listOf(0, 0, 2, 0, 0, 0, 0, 0, 4),
            )

            // ----- Act -----
            val columns = ratingsChartUiModel(ratings).columns

            // ----- Assert -----
            columns[0].tone shouldBe ChartTone.Fifth
            columns[1].tone shouldBe ChartTone.Fifth
            columns[0].fraction shouldBe 0f
            columns[2].tone shouldBe ChartTone.Lead
        }

        @Test
        fun `fraction is the count relative to the largest bucket`() {
            // ----- Arrange -----
            val ratings = RatingsDistribution(
                halfStarBuckets = listOf(1, 0, 2, 0, 0, 0, 0, 0, 4),
            )

            // ----- Act -----
            val columns = ratingsChartUiModel(ratings).columns

            // ----- Assert -----
            columns[0].fraction shouldBe 0.25f
            columns[2].fraction shouldBe 0.5f
            columns[8].fraction shouldBe 1f
        }

        @Test
        fun `all-zero buckets give zero fractions without dividing by zero`() {
            // ----- Arrange -----
            val ratings = RatingsDistribution()

            // ----- Act -----
            val columns = ratingsChartUiModel(ratings).columns

            // ----- Assert -----
            columns.map { it.fraction } shouldBe List(9) { 0f }
        }

        @Test
        fun `description of the first bucket is singular one star`() {
            // ----- Arrange -----
            val ratings = RatingsDistribution(halfStarBuckets = listOf(1, 0, 0, 0, 0, 0, 0, 0, 0))

            // ----- Act -----
            val columns = ratingsChartUiModel(ratings).columns

            // ----- Assert -----
            columns[0].contentDescription shouldBe "1 star, 1 book"
        }

        @Test
        fun `description of a half step carries the half and plural books`() {
            // ----- Arrange -----
            val ratings = RatingsDistribution(halfStarBuckets = listOf(0, 3, 0, 0, 0, 0, 0, 0, 0))

            // ----- Act -----
            val columns = ratingsChartUiModel(ratings).columns

            // ----- Assert -----
            columns[1].contentDescription shouldBe "1½ stars, 3 books"
        }

        @Test
        fun `description of the last bucket is five stars with plural zero books`() {
            // ----- Arrange -----
            val ratings = RatingsDistribution(halfStarBuckets = listOf(1, 0, 0, 0, 0, 0, 0, 0, 0))

            // ----- Act -----
            val columns = ratingsChartUiModel(ratings).columns

            // ----- Assert -----
            columns[8].contentDescription shouldBe "5 stars, 0 books"
        }
    }

    @Nested
    inner class ToRatingsHistogramCaption {
        @Test
        fun `every band gets its own caption`() {
            // ----- Arrange -----
            val bands = RatingBand.entries

            // ----- Act -----
            val captions = bands.map { it.toRatingsHistogramCaption() }

            // ----- Assert -----
            captions.distinct() shouldHaveSize bands.size
        }
    }

    @Nested
    inner class RatingsHistogramCaption {
        @Test
        fun `a narrow scope with a new reader gets the short caption`() {
            // ----- Arrange -----
            val ratings = RatingsDistribution(band = RatingBand.NEW_READER)

            // ----- Act -----
            val result = ratingsHistogramCaption(
                ratings = ratings,
                scope = StatsScope.CalendarYear(2026),
            )

            // ----- Assert -----
            result shouldBe "Half stars count."
        }

        @Test
        fun `all time keeps the band caption for a new reader`() {
            // ----- Arrange -----
            val ratings = RatingsDistribution(band = RatingBand.NEW_READER)

            // ----- Act -----
            val result = ratingsHistogramCaption(
                ratings = ratings,
                scope = StatsScope.AllTime,
            )

            // ----- Assert -----
            result shouldBe RatingBand.NEW_READER.toRatingsHistogramCaption()
        }

        @Test
        fun `a narrow scope with a classified band keeps the band caption`() {
            // ----- Arrange -----
            val ratings = RatingsDistribution(band = RatingBand.CENTRIST)

            // ----- Act -----
            val result = ratingsHistogramCaption(
                ratings = ratings,
                scope = StatsScope.Rolling(StatsWindow.LAST_6_MONTHS),
            )

            // ----- Assert -----
            result shouldBe RatingBand.CENTRIST.toRatingsHistogramCaption()
        }
    }

    @Nested
    inner class RatingsEmptyCaption {
        @Test
        fun `a scope with no finished books says so`() {
            // ----- Arrange -----
            val scope = StatsScope.CalendarYear(2025)

            // ----- Act -----
            val result = ratingsEmptyCaption(
                booksRead = 0,
                scope = scope,
            )

            // ----- Assert -----
            result shouldBe "No finished books in 2025."
        }

        @Test
        fun `a scope with finished but unrated books names the scope`() {
            // ----- Arrange -----
            val scope = StatsScope.Rolling(StatsWindow.LAST_12_MONTHS)

            // ----- Act -----
            val result = ratingsEmptyCaption(
                booksRead = 4,
                scope = scope,
            )

            // ----- Assert -----
            result shouldBe "You haven't rated any books you finished in the last 12 months."
        }

        @Test
        fun `all time asks the reader to rate a few books`() {
            // ----- Arrange -----
            val scope = StatsScope.AllTime

            // ----- Act -----
            val result = ratingsEmptyCaption(
                booksRead = 0,
                scope = scope,
            )

            // ----- Assert -----
            result shouldBe "Rate a few books you've finished and this fills in."
        }
    }
}
