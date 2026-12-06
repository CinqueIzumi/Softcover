package nl.rhaydus.softcover.feature.reading.presentation.mapper

import io.kotest.matchers.shouldBe
import io.mockk.mockk
import nl.rhaydus.softcover.core.domain.model.Book
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnHoldFoldMapperTest {
    private fun books(count: Int): List<Book> = List(count) { mockk<Book>(relaxed = true) }

    @Nested
    inner class ToOnHoldFold {
        @Test
        fun `a single book reads as one book`() {
            // ----- Arrange -----
            val books = books(count = 1)

            // ----- Act -----
            val result = books.toOnHoldFold(folded = false)

            // ----- Assert -----
            result.header.eyebrow shouldBe "On hold · 1 book"
            result.contentDescription shouldBe "On hold, 1 book"
        }

        @Test
        fun `several books read as a plural count`() {
            // ----- Arrange -----
            val books = books(count = 7)

            // ----- Act -----
            val result = books.toOnHoldFold(folded = false)

            // ----- Assert -----
            result.header.eyebrow shouldBe "On hold · 7 books"
            result.contentDescription shouldBe "On hold, 7 books"
        }

        @Test
        fun `fewer than three books fan a cover each`() {
            // ----- Arrange -----
            val books = books(count = 2)

            // ----- Act -----
            val result = books.toOnHoldFold(folded = true)

            // ----- Assert -----
            result.fanCovers.size shouldBe 2
        }

        @Test
        fun `more than three books fan only three covers`() {
            // ----- Arrange -----
            val books = books(count = 7)

            // ----- Act -----
            val result = books.toOnHoldFold(folded = true)

            // ----- Assert -----
            result.fanCovers.size shouldBe 3
        }

        @Test
        fun `a folded group is described as folded`() {
            // ----- Arrange -----
            val books = books(count = 2)

            // ----- Act -----
            val result = books.toOnHoldFold(folded = true)

            // ----- Assert -----
            result.folded shouldBe true
            result.stateDescription shouldBe "Folded"
        }

        @Test
        fun `an open group is described as open`() {
            // ----- Arrange -----
            val books = books(count = 2)

            // ----- Act -----
            val result = books.toOnHoldFold(folded = false)

            // ----- Assert -----
            result.folded shouldBe false
            result.stateDescription shouldBe "Open"
        }
    }
}
