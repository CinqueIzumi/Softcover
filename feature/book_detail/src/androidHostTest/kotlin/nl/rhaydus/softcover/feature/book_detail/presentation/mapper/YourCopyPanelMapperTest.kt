package nl.rhaydus.softcover.feature.book_detail.presentation.mapper

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import nl.rhaydus.softcover.core.component.yourcopy.YourCopyTrailing
import nl.rhaydus.softcover.core.component.yourcopy.YourCopyValue
import nl.rhaydus.softcover.core.domain.model.AcquisitionKind
import nl.rhaydus.softcover.core.domain.model.AcquisitionSource
import nl.rhaydus.softcover.core.domain.model.BookCopy
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.PricePaid
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.uibinding.acquisition.toLabel
import nl.rhaydus.softcover.feature.book_detail.presentation.TEST_CURRENCIES
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class YourCopyPanelMapperTest {
    @Nested
    inner class ToYourCopyPanel {
        @Test
        fun `shows an empty row for a copy without a source`() {
            // ----- Arrange -----
            val copy = BookCopy(bookId = 1)

            // ----- Act -----
            val result = copy.toYourCopyPanel(
                currencies = TEST_CURRENCIES,
                recommendations = emptyList(),
                recommenders = emptyList(),
            )

            // ----- Assert -----
            result.rows.first().key shouldBe WHERE_YOU_GOT_IT_ROW_KEY
            result.rows.first().value.shouldBeInstanceOf<YourCopyValue.Empty>()
        }

        @Test
        fun `shows the preset's label for a preset source`() {
            // ----- Arrange -----
            val copy = BookCopy(
                bookId = 1,
                source = AcquisitionSource.Preset(kind = AcquisitionKind.BOUGHT_SECOND_HAND),
            )

            // ----- Act -----
            val result = copy.toYourCopyPanel(
                currencies = TEST_CURRENCIES,
                recommendations = emptyList(),
                recommenders = emptyList(),
            )

            // ----- Assert -----
            result.rows.first().value shouldBe YourCopyValue.Set(text = AcquisitionKind.BOUGHT_SECOND_HAND.toLabel())
        }

        @Test
        fun `shows the custom text for another source`() {
            // ----- Arrange -----
            val copy = BookCopy(
                bookId = 1,
                source = AcquisitionSource.Other(text = "A street stall"),
            )

            // ----- Act -----
            val result = copy.toYourCopyPanel(
                currencies = TEST_CURRENCIES,
                recommendations = emptyList(),
                recommenders = emptyList(),
            )

            // ----- Assert -----
            result.rows.first().value shouldBe YourCopyValue.Set(text = "A street stall")
        }

        @Test
        fun `shows the price after the source`() {
            // ----- Arrange -----
            val copy = BookCopy(
                bookId = 1,
                source = AcquisitionSource.Other(text = "A street stall"),
                price = PricePaid(
                    amountThousandths = 14_500,
                    currencyCode = "EUR",
                ),
            )

            // ----- Act -----
            val result = copy.toYourCopyPanel(
                currencies = TEST_CURRENCIES,
                recommendations = emptyList(),
                recommenders = emptyList(),
            )

            // ----- Assert -----
            result.rows.first().value shouldBe YourCopyValue.Set(text = "A street stall")
            result.rows.first().trailing shouldBe YourCopyTrailing.Text(text = "€14.50")
        }

        @Test
        fun `shows the price and keeps the invitation when there is no source`() {
            // ----- Arrange -----
            val copy = BookCopy(
                bookId = 1,
                price = PricePaid(
                    amountThousandths = 1_450_000,
                    currencyCode = "JPY",
                ),
            )

            // ----- Act -----
            val result = copy.toYourCopyPanel(
                currencies = TEST_CURRENCIES,
                recommendations = emptyList(),
                recommenders = emptyList(),
            )

            // ----- Assert -----
            result.rows.first().value shouldBe YourCopyValue.Empty(invitation = "Add where you got it")
            result.rows.first().trailing shouldBe YourCopyTrailing.Text(text = "¥1450")
        }

        @Test
        fun `shows no price for a copy without one`() {
            // ----- Arrange -----
            val copy = BookCopy(
                bookId = 1,
                source = AcquisitionSource.Other(text = "A street stall"),
            )

            // ----- Act -----
            val result = copy.toYourCopyPanel(
                currencies = TEST_CURRENCIES,
                recommendations = emptyList(),
                recommenders = emptyList(),
            )

            // ----- Assert -----
            result.rows.first().trailing.shouldBeNull()
        }

        @Test
        fun `shows no price when its currency is not in the catalogue`() {
            // ----- Arrange -----
            val copy = BookCopy(
                bookId = 1,
                price = PricePaid(
                    amountThousandths = 14_500,
                    currencyCode = "XXX",
                ),
            )

            // ----- Act -----
            val result = copy.toYourCopyPanel(
                currencies = TEST_CURRENCIES,
                recommendations = emptyList(),
                recommenders = emptyList(),
            )

            // ----- Assert -----
            result.rows.first().trailing.shouldBeNull()
        }
    }

    @Nested
    inner class RecommendedByRow {
        private val copy = BookCopy(bookId = 1)

        private val recommenders = listOf(
            Recommender(
                id = 1,
                name = "Sam",
                note = null,
            ),
            Recommender(
                id = 2,
                name = "Mum",
                note = null,
            ),
            Recommender(
                id = 3,
                name = "Jun",
                note = null,
            ),
        )

        private fun recommendation(
            recommenderId: Long,
            note: String? = null,
        ) = BookRecommendation(
            bookId = 1,
            recommenderId = recommenderId,
            note = note,
        )

        private fun row(recommendations: List<BookRecommendation>) = copy.toYourCopyPanel(
            currencies = TEST_CURRENCIES,
            recommendations = recommendations,
            recommenders = recommenders,
        ).rows[1]

        @Test
        fun `invites the reader to add who recommended it when nobody did`() {
            // ----- Arrange -----
            val recommendations = emptyList<BookRecommendation>()

            // ----- Act -----
            val result = row(recommendations)

            // ----- Assert -----
            result.key shouldBe RECOMMENDED_BY_ROW_KEY
            result.value shouldBe YourCopyValue.Empty(invitation = "Add who recommended it")
            result.caption.shouldBeNull()
        }

        @Test
        fun `names a single person`() {
            // ----- Arrange -----
            val recommendations = listOf(recommendation(recommenderId = 1))

            // ----- Act -----
            val result = row(recommendations)

            // ----- Assert -----
            result.value shouldBe YourCopyValue.Set(text = "Sam")
        }

        @Test
        fun `joins two people with and`() {
            // ----- Arrange -----
            val recommendations = listOf(recommendation(recommenderId = 1), recommendation(recommenderId = 2))

            // ----- Act -----
            val result = row(recommendations)

            // ----- Assert -----
            result.value shouldBe YourCopyValue.Set(text = "Sam and Mum")
        }

        @Test
        fun `separates three people with commas and a final and`() {
            // ----- Arrange -----
            val recommendations = listOf(
                recommendation(recommenderId = 1),
                recommendation(recommenderId = 2),
                recommendation(recommenderId = 3),
            )

            // ----- Act -----
            val result = row(recommendations)

            // ----- Assert -----
            result.value shouldBe YourCopyValue.Set(text = "Sam, Mum and Jun")
        }

        @Test
        fun `quotes the note when exactly one person recommended it`() {
            // ----- Arrange -----
            val recommendations = listOf(
                recommendation(
                    recommenderId = 1,
                    note = "  Read it on holiday  ",
                ),
            )

            // ----- Act -----
            val result = row(recommendations)

            // ----- Assert -----
            result.caption shouldBe "“Read it on holiday”"
        }

        @Test
        fun `shows no caption for a blank note`() {
            // ----- Arrange -----
            val recommendations = listOf(
                recommendation(
                    recommenderId = 1,
                    note = "   ",
                ),
            )

            // ----- Act -----
            val result = row(recommendations)

            // ----- Assert -----
            result.caption.shouldBeNull()
        }

        @Test
        fun `shows no caption when several people recommended it`() {
            // ----- Arrange -----
            val recommendations = listOf(
                recommendation(
                    recommenderId = 1,
                    note = "Loved it",
                ),
                recommendation(
                    recommenderId = 2,
                    note = "Me too",
                ),
            )

            // ----- Act -----
            val result = row(recommendations)

            // ----- Assert -----
            result.caption.shouldBeNull()
        }

        @Test
        fun `skips a recommendation whose recommender is unknown`() {
            // ----- Arrange -----
            val recommendations = listOf(
                recommendation(
                    recommenderId = 99,
                    note = "Ghost",
                ),
                recommendation(
                    recommenderId = 2,
                    note = "Mine",
                ),
            )

            // ----- Act -----
            val result = row(recommendations)

            // ----- Assert -----
            result.value shouldBe YourCopyValue.Set(text = "Mum")
            result.caption shouldBe "“Mine”"
        }

        @Test
        fun `invites the reader when every recommender is unknown`() {
            // ----- Arrange -----
            val recommendations = listOf(recommendation(recommenderId = 99))

            // ----- Act -----
            val result = row(recommendations)

            // ----- Assert -----
            result.value shouldBe YourCopyValue.Empty(invitation = "Add who recommended it")
        }
    }
}
