package nl.rhaydus.softcover.core.profile.domain.mapper

import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommenderPageMapperTest {
    private val recommender = Recommender(
        id = 1L,
        name = "Sam",
        note = null,
    )

    private fun libraryBook(
        id: Int,
        status: BookStatus,
        rating: Double? = null,
        dateAdded: String = "2024-01-01",
        title: String = "Book $id",
    ): Book {
        val base = readBook(id = id)

        return base.copy(
            bookTitle = title,
            userBook = base.userBook?.copy(
                status = status,
                rating = rating,
                dateAdded = dateAdded,
            ),
        )
    }

    private fun recommendation(
        bookId: Int,
        note: String? = null,
    ) = BookRecommendation(
        bookId = bookId,
        recommenderId = recommender.id,
        note = note,
    )

    private fun pageOf(books: List<Book>) = toRecommenderPage(
        recommender = recommender,
        picks = books
            .map { recommendation(bookId = it.id) }
            .toLibraryPicks(books = books),
    )

    @Nested
    inner class ToLibraryPicks {
        @Test
        fun `a recommendation whose book is not in the library is dropped`() {
            // ----- Arrange -----
            val books = listOf(
                libraryBook(
                    id = 1,
                    status = BookStatus.Read,
                ),
            )

            // ----- Act -----
            val result = listOf(recommendation(bookId = 1), recommendation(bookId = 99))
                .toLibraryPicks(books = books)

            // ----- Assert -----
            result.map { it.book.id } shouldBe listOf(1)
        }

        @Test
        fun `a recommendation whose book has no status is dropped`() {
            // ----- Arrange -----
            val books = listOf(
                libraryBook(
                    id = 1,
                    status = BookStatus.None,
                ),
            )

            // ----- Act -----
            val result = listOf(recommendation(bookId = 1)).toLibraryPicks(books = books)

            // ----- Assert -----
            result shouldBe emptyList()
        }

        @Test
        fun `the note and the user rating carry onto the recommended book`() {
            // ----- Arrange -----
            val books = listOf(
                libraryBook(
                    id = 1,
                    status = BookStatus.Read,
                    rating = 4.5,
                ),
            )

            // ----- Act -----
            val result = listOf(
                recommendation(
                    bookId = 1,
                    note = "Read it twice",
                ),
            )
                .toLibraryPicks(books = books)

            // ----- Assert -----
            result.map { it.note to it.rating } shouldBe listOf("Read it twice" to 4.5)
        }
    }

    @Nested
    inner class ToRecommenderPage {
        @Test
        fun `want to read, reading and paused picks share one list, newest added first`() {
            // ----- Arrange -----
            val books = listOf(
                libraryBook(
                    id = 1,
                    status = BookStatus.WantToRead,
                    dateAdded = "2024-01-01",
                ),
                libraryBook(
                    id = 2,
                    status = BookStatus.Reading,
                    dateAdded = "2024-03-01",
                ),
                libraryBook(
                    id = 3,
                    status = BookStatus.Paused,
                    dateAdded = "2024-02-01",
                ),
            )

            // ----- Act -----
            val page = pageOf(books)

            // ----- Assert -----
            page.stillOnYourList.map { it.book.id } shouldBe listOf(2, 3, 1)
        }

        @Test
        fun `read picks are ordered by rating, unrated last, then by title`() {
            // ----- Arrange -----
            val books = listOf(
                libraryBook(
                    id = 1,
                    status = BookStatus.Read,
                    rating = null,
                    title = "Apple",
                ),
                libraryBook(
                    id = 2,
                    status = BookStatus.Read,
                    rating = 3.0,
                    title = "Zebra",
                ),
                libraryBook(
                    id = 3,
                    status = BookStatus.Read,
                    rating = 5.0,
                    title = "Mango",
                ),
                libraryBook(
                    id = 4,
                    status = BookStatus.Read,
                    rating = 3.0,
                    title = "Cherry",
                ),
            )

            // ----- Act -----
            val page = pageOf(books)

            // ----- Assert -----
            page.read.map { it.book.id } shouldBe listOf(3, 4, 2, 1)
        }

        @Test
        fun `did not finish picks are newest added first and stay out of the other groups`() {
            // ----- Arrange -----
            val books = listOf(
                libraryBook(
                    id = 1,
                    status = BookStatus.DidNotFinish,
                    dateAdded = "2024-01-01",
                ),
                libraryBook(
                    id = 2,
                    status = BookStatus.DidNotFinish,
                    dateAdded = "2024-05-01",
                ),
                libraryBook(
                    id = 3,
                    status = BookStatus.Read,
                ),
            )

            // ----- Act -----
            val page = pageOf(books)

            // ----- Assert -----
            listOf(
                page.didNotFinish.map { it.book.id },
                page.read.map { it.book.id },
                page.stillOnYourList.map { it.book.id },
            ) shouldBe listOf(listOf(2, 1), listOf(3), emptyList())
        }
    }

    @Nested
    inner class ToRecommenderRecord {
        @Test
        fun `the record counts the library picks, the read picks and the still on your list picks`() {
            // ----- Arrange -----
            val books = listOf(
                libraryBook(
                    id = 1,
                    status = BookStatus.Read,
                ),
                libraryBook(
                    id = 2,
                    status = BookStatus.Read,
                ),
                libraryBook(
                    id = 3,
                    status = BookStatus.WantToRead,
                ),
                libraryBook(
                    id = 4,
                    status = BookStatus.Paused,
                ),
                libraryBook(
                    id = 5,
                    status = BookStatus.DidNotFinish,
                ),
                libraryBook(
                    id = 6,
                    status = BookStatus.None,
                ),
            )

            // ----- Act -----
            val record = books
                .map { recommendation(bookId = it.id) }
                .toLibraryPicks(books = books)
                .toRecommenderRecord()

            // ----- Assert -----
            record shouldBe RecommenderRecord(
                recommended = 5,
                read = 2,
                averageRating = null,
                stillOnYourList = 2,
            )
        }

        @Test
        fun `two rated read picks give no average`() {
            // ----- Arrange -----
            val books = listOf(
                libraryBook(
                    id = 1,
                    status = BookStatus.Read,
                    rating = 5.0,
                ),
                libraryBook(
                    id = 2,
                    status = BookStatus.Read,
                    rating = 3.0,
                ),
            )

            // ----- Act -----
            val record = pageOf(books).record

            // ----- Assert -----
            record.averageRating shouldBe null
        }

        @Test
        fun `three rated read picks give their mean`() {
            // ----- Arrange -----
            val books = listOf(
                libraryBook(
                    id = 1,
                    status = BookStatus.Read,
                    rating = 5.0,
                ),
                libraryBook(
                    id = 2,
                    status = BookStatus.Read,
                    rating = 4.0,
                ),
                libraryBook(
                    id = 3,
                    status = BookStatus.Read,
                    rating = 3.0,
                ),
            )

            // ----- Act -----
            val record = pageOf(books).record

            // ----- Assert -----
            record.averageRating shouldBe 4.0
        }

        @Test
        fun `unrated read picks count as read but not towards the average threshold`() {
            // ----- Arrange -----
            val books = listOf(
                libraryBook(
                    id = 1,
                    status = BookStatus.Read,
                    rating = 5.0,
                ),
                libraryBook(
                    id = 2,
                    status = BookStatus.Read,
                    rating = 3.0,
                ),
                libraryBook(
                    id = 3,
                    status = BookStatus.Read,
                ),
                libraryBook(
                    id = 4,
                    status = BookStatus.Read,
                ),
            )

            // ----- Act -----
            val record = pageOf(books).record

            // ----- Assert -----
            record.read to record.averageRating shouldBe (4 to null)
        }

        @Test
        fun `ratings on picks that were not read stay out of the average`() {
            // ----- Arrange -----
            val books = listOf(
                libraryBook(
                    id = 1,
                    status = BookStatus.Read,
                    rating = 4.0,
                ),
                libraryBook(
                    id = 2,
                    status = BookStatus.Read,
                    rating = 4.0,
                ),
                libraryBook(
                    id = 3,
                    status = BookStatus.Read,
                    rating = 4.0,
                ),
                libraryBook(
                    id = 4,
                    status = BookStatus.DidNotFinish,
                    rating = 1.0,
                ),
            )

            // ----- Act -----
            val record = pageOf(books).record

            // ----- Assert -----
            record.averageRating shouldBe 4.0
        }
    }
}
