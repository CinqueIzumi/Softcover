package nl.rhaydus.softcover.core.domain.model

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ProgressReachesEndTest {
    // ----- Fixtures -----

    private fun book(
        pages: Int? = null,
        audioSeconds: Int? = null,
    ): Book = mockk<Book>().also { book ->
        val edition = mockk<BookEdition> {
            every {
                this@mockk.pages
            } returns pages

            every {
                this@mockk.audioSeconds
            } returns audioSeconds
        }

        every {
            book.currentEdition
        } returns edition
    }

    @Nested
    inner class Pages {
        @Test
        fun `the last page reaches the end`() {
            // ----- Arrange -----
            val book = book(pages = 320)

            // ----- Act -----
            val result = book.progressReachesEnd(
                newPage = 320,
                newSeconds = null,
            )

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `a page before the last does not reach the end`() {
            // ----- Arrange -----
            val book = book(pages = 320)

            // ----- Act -----
            val result = book.progressReachesEnd(
                newPage = 319,
                newSeconds = null,
            )

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `a page past the last does not reach the end`() {
            // ----- Arrange -----
            val book = book(pages = 320)

            // ----- Act -----
            val result = book.progressReachesEnd(
                newPage = 321,
                newSeconds = null,
            )

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `an edition without a page count never reaches the end`() {
            // ----- Arrange -----
            val book = book(pages = null)

            // ----- Act -----
            val result = book.progressReachesEnd(
                newPage = 320,
                newSeconds = null,
            )

            // ----- Assert -----
            result shouldBe false
        }
    }

    @Nested
    inner class Seconds {
        @Test
        fun `the full length reaches the end`() {
            // ----- Arrange -----
            val book = book(audioSeconds = 36_000)

            // ----- Act -----
            val result = book.progressReachesEnd(
                newPage = null,
                newSeconds = 36_000,
            )

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `past the full length reaches the end`() {
            // ----- Arrange -----
            val book = book(audioSeconds = 36_000)

            // ----- Act -----
            val result = book.progressReachesEnd(
                newPage = null,
                newSeconds = 36_001,
            )

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `short of the full length does not reach the end`() {
            // ----- Arrange -----
            val book = book(audioSeconds = 36_000)

            // ----- Act -----
            val result = book.progressReachesEnd(
                newPage = null,
                newSeconds = 35_999,
            )

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `an edition without a length never reaches the end`() {
            // ----- Arrange -----
            val book = book(audioSeconds = null)

            // ----- Act -----
            val result = book.progressReachesEnd(
                newPage = null,
                newSeconds = 36_000,
            )

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `seconds decide when both positions are given`() {
            // ----- Arrange -----
            val book = book(
                pages = 320,
                audioSeconds = 36_000,
            )

            // ----- Act -----
            val result = book.progressReachesEnd(
                newPage = 320,
                newSeconds = 100,
            )

            // ----- Assert -----
            result shouldBe false
        }
    }

    @Nested
    inner class NoEdition {
        @Test
        fun `a book without a current edition never reaches the end`() {
            // ----- Arrange -----
            val book = mockk<Book> {
                every {
                    currentEdition
                } returns null
            }

            // ----- Act -----
            val result = book.progressReachesEnd(
                newPage = 320,
                newSeconds = null,
            )

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `no position never reaches the end`() {
            // ----- Arrange -----
            val book = book(pages = 320)

            // ----- Act -----
            val result = book.progressReachesEnd(
                newPage = null,
                newSeconds = null,
            )

            // ----- Assert -----
            result shouldBe false
        }
    }
}
